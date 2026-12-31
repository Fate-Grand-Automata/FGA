#!/usr/bin/env python3
"""Make a drop-screen template for a material from its Atlas Academy item images.

Requires numpy and opencv-python-headless; `--screenshot` also needs Pillow. Downloads
`<id>.png` (transparent icon) and `<id>_bordered.png` (the icon on its rarity frame), scales
the bordered image to its 720p drop-screen size, crops it around the item, and cross-matches
the result against every existing material template.

Make a template:

    make_material_template.py 6565 --out app/src/main/res/drawable/mat_amber_of_dark_seas.png

Score it against a real drop screenshot as well:

    make_material_template.py 6565 --out ... --screenshot drops.png

Check that SCALE still holds, using a template cut from a screenshot:

    make_material_template.py 6103 --calibrate app/src/main/res/drawable/mat_skill_red_lancer.png
"""

import argparse
import glob
import os
import sys
import urllib.request

try:
    import cv2
    import numpy as np
except ImportError:
    sys.exit("numpy and opencv-python-headless are required")

# JP gets new materials first and has every item's art.
ATLAS_URL = "https://static.atlasacademy.io/JP/Items/{name}.png"
DRAWABLES = "app/src/main/res/drawable"

# Bordered image -> 720p drop screen; a 128px icon appears 90px wide.
SCALE = 0.705
# Top-left of the 128x128 icon inside the 142x155 bordered image.
ICON_OFFSET = (7, 7)
# Box (x0, y0, x1, y1) a template must stay inside, in the scaled bordered image: the frame's
# inner area, which is x 7-92 and y 7-92 on every rarity, minus 5px at the top and bottom
# where the frame's 45-degree corners reach in.
INSIDE_FRAME = (7, 12, 93, 88)
# Background kept around the item's silhouette, in 720p pixels.
MARGIN = 3
MIN_SIMILARITY = 0.8  # default of the app's min_similarity setting
WARN_SIMILARITY = 0.7


def download(item_id: int, bordered: bool) -> np.ndarray:
    """An Atlas Academy item image: the bordered one in BGR(A), the icon in BGRA."""
    name = f"{item_id}_bordered" if bordered else str(item_id)
    request = urllib.request.Request(ATLAS_URL.format(name=name), headers={"User-Agent": "make-material-template"})
    with urllib.request.urlopen(request) as response:
        data = np.frombuffer(response.read(), np.uint8)
    return cv2.imdecode(data, cv2.IMREAD_UNCHANGED)


def scale_bordered(bordered: np.ndarray, scale: float = SCALE) -> np.ndarray:
    """The bordered image in BGR at its size on the 720p drop screen."""
    resized = cv2.resize(bordered, None, fx=scale, fy=scale, interpolation=cv2.INTER_AREA)
    return resized[:, :, :3]


def crop_box(icon: np.ndarray) -> tuple[int, int, int, int]:
    """The template's box (x0, y0, x1, y1) in the scaled bordered image.

    Covers the item's silhouette plus MARGIN, clamped to INSIDE_FRAME so no part of the
    frame ends up in the template.
    """
    ys, xs = np.nonzero(icon[:, :, 3] > 0)
    ox, oy = ICON_OFFSET

    def to_720p(value: float) -> int:
        return round(value * SCALE)

    inside_x0, inside_y0, inside_x1, inside_y1 = INSIDE_FRAME
    x0 = max(inside_x0, to_720p(ox + xs.min()) - MARGIN)
    y0 = max(inside_y0, to_720p(oy + ys.min()) - MARGIN)
    x1 = min(inside_x1, to_720p(ox + xs.max() + 1) + MARGIN)
    y1 = min(inside_y1, to_720p(oy + ys.max() + 1) + MARGIN)
    return x0, y0, x1, y1


def best_match(image: np.ndarray, template: np.ndarray) -> float | None:
    """The highest grayscale TM_CCOEFF_NORMED score of a BGR template in a BGR image, as the
    app scores a Pattern; None if the template is larger than the image."""
    if image.shape[0] < template.shape[0] or image.shape[1] < template.shape[1]:
        return None
    gray_image = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
    gray_template = cv2.cvtColor(template, cv2.COLOR_BGR2GRAY)
    return float(cv2.matchTemplate(gray_image, gray_template, cv2.TM_CCOEFF_NORMED).max())


def report_confusion(template: np.ndarray, drop: np.ndarray, out_path: str | None) -> None:
    """Prints how close the new template comes to the existing material templates.

    Both directions matter: the new template must not match another material's drop, and
    no existing template may match the new material's drop.
    """
    scores = []
    for path in sorted(glob.glob(os.path.join(DRAWABLES, "mat_*.png"))):
        if out_path and os.path.abspath(path) == os.path.abspath(out_path):
            continue
        other = cv2.imread(path, cv2.IMREAD_COLOR)
        name = os.path.basename(path)
        pairs = [
            (best_match(other, template), f"new template in {name}"),
            (best_match(drop, other), f"{name} in new drop"),
        ]
        scores.extend(pair for pair in pairs if pair[0] is not None)
    scores.sort(reverse=True)
    print("Closest existing materials:")
    for score, label in scores[:5]:
        flag = "  <-- too close" if score >= WARN_SIMILARITY else ""
        print(f"  {score:.3f}  {label}{flag}")


def score_screenshot(template: np.ndarray, path: str) -> None:
    """Prints the template's best score in a drop screenshot, scaled to 720p like the app does."""
    # crop_template needs Pillow, so it's only imported here. No bytecode keeps a __pycache__
    # out of the other skill's folder.
    sys.dont_write_bytecode = True
    sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "extract-template-asset"))
    from crop_template import IMAGE_H, game_area

    image = cv2.imread(path, cv2.IMREAD_COLOR)
    ax, ay, aw, ah = game_area(image.shape[1], image.shape[0])
    area = image[ay:ay + ah, ax:ax + aw]
    if ah != IMAGE_H:
        area = cv2.resize(area, (round(aw * IMAGE_H / ah), IMAGE_H), interpolation=cv2.INTER_AREA)
    score = best_match(area, template)
    verdict = "matches" if score >= MIN_SIMILARITY else "DOES NOT MATCH"
    print(f"{path}: {score:.3f} ({verdict} at {MIN_SIMILARITY})")


def calibrate(bordered: np.ndarray, template_path: str) -> None:
    """Prints the scale at which an existing template best matches the bordered image."""
    template = cv2.imread(template_path, cv2.IMREAD_COLOR)
    results = []
    for scale in np.arange(0.66, 0.75, 0.0025):
        score = best_match(scale_bordered(bordered, scale), template)
        if score is not None:
            results.append((score, scale))
    if not results:
        sys.exit(f"{template_path} is larger than the frame; calibrate with a template cut inside it")
    score, scale = max(results)
    print(f"best scale {scale:.4f} (SCALE is {SCALE}), score {score:.3f}")


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("item_id", type=int, help="Atlas Academy item ID")
    parser.add_argument("--out", help="where to write the template, e.g. app/src/main/res/drawable/mat_x.png")
    parser.add_argument("--screenshot", action="append", default=[], help="drop screenshot to score against; repeatable")
    parser.add_argument("--calibrate", metavar="TEMPLATE", help="existing template of this item to fit SCALE against")
    args = parser.parse_args()

    bordered = download(args.item_id, bordered=True)
    if args.calibrate:
        calibrate(bordered, args.calibrate)
        return

    icon = download(args.item_id, bordered=False)
    drop = scale_bordered(bordered)
    x0, y0, x1, y1 = crop_box(icon)
    template = drop[y0:y1, x0:x1]
    print(f"template {template.shape[1]}x{template.shape[0]}")

    report_confusion(template, drop, args.out)
    for path in args.screenshot:
        score_screenshot(template, path)
    if args.out:
        if not cv2.imwrite(args.out, template):
            sys.exit(f"could not write {args.out}")
        print(f"wrote {args.out}")


if __name__ == "__main__":
    main()
