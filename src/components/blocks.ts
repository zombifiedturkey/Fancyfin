/** Shared class strings for the Blocks look: flat solid colour, square corners, 4px gaps. */

/** A block in the top bar. The page you are on turns cream. */
export const barBlock =
	"flex h-full min-w-0 items-center justify-center whitespace-nowrap bg-charcoal px-4 text-2xl font-extrabold text-ink transition-colors hover:bg-glass-strong data-[status=active]:bg-ink data-[status=active]:text-ember";

/** A full-width title block above a row or section. */
export const rowTitle =
	"flex h-8 items-center bg-charcoal px-3 text-xl font-extrabold text-ink";

/** Buttons: a cream block for the main action, charcoal for the rest. */
export const btnPrimary =
	"inline-flex h-11 cursor-pointer items-center justify-center gap-2 bg-ink px-6 text-xl font-extrabold text-ember transition-colors hover:bg-paper";
export const btnBlock =
	"inline-flex h-11 cursor-pointer items-center justify-center gap-2 bg-charcoal px-6 text-xl font-extrabold text-ink transition-colors hover:bg-glass-strong";

/** The colours tiles take in turn. */
export const TILE_COLORS = [
	{ bg: "bg-tomato", fg: "text-ember", sub: "text-ember/75" },
	{ bg: "bg-ocean", fg: "text-ink", sub: "text-ice" },
	{ bg: "bg-teal", fg: "text-mist", sub: "text-mist/80" },
	{ bg: "bg-paper", fg: "text-ink-dark", sub: "text-ink-dark/70" },
	{ bg: "bg-charcoal", fg: "text-ink", sub: "text-ink-muted" },
] as const;

export function tileColor(index: number) {
	return TILE_COLORS[
		index % TILE_COLORS.length
	] as (typeof TILE_COLORS)[number];
}
