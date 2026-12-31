/**
 * Accounts-home layout density (desktop).
 *
 * Behaviour adapted (idea only, no code copied) from ServerBox's
 * ServerListDensity (lollipopkit/ServerBox, AGPL), matching the Android
 * accounts home: four modes auto/cards/rows/grid, where auto simulates
 * placement and picks cards when at least 90% of items fit completely in
 * the viewport, otherwise rows when they fit, otherwise grid. Large text
 * (fontScale > 1.25) rules grid out, mirroring ServerBox.
 */
export type AccountsLayoutMode = "auto" | "cards" | "rows" | "grid";
export type ResolvedAccountsLayout = "cards" | "rows" | "grid";

export const ACCOUNTS_LAYOUT_MODES: AccountsLayoutMode[] = ["auto", "cards", "rows", "grid"];

const CARD_HEIGHT = 148;
const ROW_HEIGHT = 56;
const SPACING = 12;
const CARD_MIN_WIDTH = 320;

export function accountsLayoutFromSetting(value: string | null | undefined): AccountsLayoutMode {
  switch ((value || "").toLowerCase()) {
    case "cards":
      return "cards";
    case "rows":
      return "rows";
    case "grid":
      return "grid";
    default:
      return "auto";
  }
}

export function accountsCardColumns(width: number): number {
  if (width <= 0) return 1;
  return Math.min(4, Math.max(1, Math.floor((width + SPACING) / (CARD_MIN_WIDTH + SPACING))));
}

export function accountsGridColumns(width: number): number {
  if (width < 700) return 2;
  if (width < 1100) return 3;
  return 4;
}

function fitsRatio(visible: number, total: number): boolean {
  return total <= 1 || visible * 10 >= total * 9;
}

/** Items completely inside `height`, masonry-style shortest column. */
function visibleCount(count: number, columns: number, itemH: number, height: number): number {
  if (count <= 0 || height <= 0) return 0;
  const cols = new Array<number>(columns).fill(0);
  let visible = 0;
  for (let i = 0; i < count; i++) {
    let shortest = 0;
    for (let c = 1; c < columns; c++) {
      if (cols[c] < cols[shortest] - 0.5) shortest = c;
    }
    const top = cols[shortest] + (cols[shortest] > 0 ? SPACING : 0);
    const bottom = top + itemH;
    cols[shortest] = bottom;
    if (bottom <= height + 0.5) visible++;
  }
  return visible;
}

/**
 * What `mode` actually draws for `count` accounts in a viewport of
 * `width` x `height` (the list area, summary already excluded).
 */
export function resolveAccountsLayout(
  mode: AccountsLayoutMode,
  count: number,
  width: number,
  height: number,
  fontScale: number = 1
): ResolvedAccountsLayout {
  const allowGrid = fontScale <= 1.25;
  if (mode === "grid" && !allowGrid) return "rows";
  if (mode !== "auto") return mode;
  if (count <= 1) return "cards";

  const columns = accountsCardColumns(width);
  const cardH = CARD_HEIGHT * (1 + Math.max(0, fontScale - 1) * 0.35);
  const visibleCards = visibleCount(count, columns, cardH, height);
  if (fitsRatio(visibleCards, count)) return "cards";

  const visibleRows = visibleCount(count, 1, ROW_HEIGHT, height);
  if (visibleRows > visibleCards && fitsRatio(visibleRows, count)) return "rows";

  if (!allowGrid) return visibleCards >= visibleRows ? "cards" : "rows";
  return "grid";
}
