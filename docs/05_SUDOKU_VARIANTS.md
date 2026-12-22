# Variants (M3; each needs separate proof and generator)
| Variant | Rules / model | Generation and acceptance |
|---|---|---|
| Diagonal | Classic + both main diagonals all distinct | Generate full grid under both constraints; duplicate diagonal rejected even if classic valid |
| Killer | Classic + partitioned connected cages; target sum; no duplicate inside cage | Derive cages from solution; feasible sum bounds; exact solver includes cages; validate cage coverage/connectivity and unique solution |
| Jigsaw | Irregular connected regions of N cells, rows/columns unchanged | Generate or curate region maps; verify partition/connectivity, then solve; region map displayed with strong outline |
| Thermo | Each path strictly increasing from bulb, adjacent distinct cells; overlaps allowed only if consistent | Derive paths from solved values; validate path geometry and bounds; test repeated/reversed paths |
| Arrow | Circle single value equals sum of path cells; contiguous path excluding circle | Derive valid arrows from full solution; specify intersections; arithmetic propagation and full sum checks |
| Samurai | Five overlapping 9×9 grids in 21×21 coordinate space; shared 3×3 overlaps are same cells | Exact solver global coordinate mapping; validate all five boards, one shared value per overlap; pan/zoom/focus navigation |
| Mini/Rectangular/Giant | 4×4 2×2, 6×6 2×3, 12×12 3×4, 16×16 4×4 | General engine only where supported; digit/symbol mapping, scrolling and accessible cell navigation |

Variant difficulty separate per ruleset; no classic times comparison. Implement constraint-specific logical hints (cage combinations, thermo min/max, diagonal singles, arrow sum bounds, shared-cell logic) with fixtures. Each variant may launch with limited verified tiers; show exact tier list. Do not expose a variant until unique generation, serialization, correctness, local help text and both themes pass. Complex variant generation can use an original validated bundled bank as first implementation, document bank size and provenance; no competitor scraping.
