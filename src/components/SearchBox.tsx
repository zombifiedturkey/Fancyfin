import type { BaseItemDto } from "@jellyfin/sdk/lib/generated-client/models/base-item-dto";
import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { posterImage } from "../lib/images";
import { useMissingResults } from "../lib/missing-queries";
import { usePeek } from "../lib/peek";
import { useSearchResults } from "../lib/queries";
import { type TmdbTitle, tmdbImage } from "../lib/tmdb";
import { tmdbPeekId } from "../lib/tmdb-detail";
import { AddToArrButton } from "./AddToArrButton";
import { FadeImage } from "./FadeImage";

const MAX_PER_GROUP = 5;

function detail(item: BaseItemDto): string {
	const kind = item.Type === "Series" ? "TV show" : "Movie";
	const extra =
		item.Type === "Series" && item.ChildCount
			? item.ChildCount === 1
				? "1 season"
				: `${item.ChildCount} seasons`
			: item.ProductionYear
				? String(item.ProductionYear)
				: "";
	return extra ? `${kind} · ${extra}` : kind;
}

function Row({
	item,
	active,
	onPick,
	onHover,
}: {
	item: BaseItemDto;
	active: boolean;
	onPick: () => void;
	onHover: () => void;
}) {
	const title = item.Name ?? "Untitled";
	const src = posterImage(item, 120);
	return (
		<li>
			<button
				type="button"
				onClick={onPick}
				onMouseEnter={onHover}
				className={`mt-1 flex w-full cursor-pointer items-center gap-3 p-1 text-left ${active ? "bg-ocean" : "bg-soot hover:bg-charcoal"}`}
			>
				<span className="relative aspect-[2/3] w-10 shrink-0 overflow-hidden bg-charcoal">
					{src && (
						<FadeImage
							key={src}
							src={src}
							className="absolute inset-0 size-full object-cover"
						/>
					)}
				</span>
				<span className="min-w-0">
					<span className="block truncate text-xl font-extrabold">{title}</span>
					<span className="block truncate text-base font-bold text-ink-muted">
						{detail(item)}
					</span>
				</span>
			</button>
		</li>
	);
}

/** A title from TMDB that the library doesn't have, with an Add button for Radarr or Sonarr. */
function MissingRow({
	title,
	onPick,
}: {
	title: TmdbTitle;
	onPick: (title: TmdbTitle) => void;
}) {
	return (
		<li className="mt-1 flex items-center gap-3 bg-soot p-1">
			<button
				type="button"
				onClick={() => onPick(title)}
				className="flex min-w-0 flex-1 cursor-pointer items-center gap-3 text-left"
			>
				<span className="relative aspect-[2/3] w-10 shrink-0 overflow-hidden bg-charcoal">
					{title.poster && (
						<FadeImage
							key={title.poster}
							src={tmdbImage(title.poster, "w342")}
							className="absolute inset-0 size-full object-cover"
						/>
					)}
				</span>
				<span className="min-w-0">
					<span className="block truncate text-xl font-extrabold">
						{title.title}
					</span>
					<span className="block truncate text-base font-bold text-ink-muted">
						{title.kind === "tv" ? "TV show" : "Movie"}
						{title.year ? ` · ${title.year}` : ""}
					</span>
				</span>
			</button>
			<AddToArrButton title={title} variant="row" />
		</li>
	);
}

/**
 * Magnifying glass in the nav that expands into a search box. Results drop down in a small glass panel
 * at the top right; picking one opens that title's floating detail panel.
 */
export function SearchBox({
	onOpenChange,
}: {
	onOpenChange?: (open: boolean) => void;
}) {
	const peek = usePeek();
	const [open, setOpenState] = useState(false);
	const [text, setText] = useState("");
	const [term, setTerm] = useState("");
	const [activeIndex, setActiveIndex] = useState(0);
	const wrapperRef = useRef<HTMLDivElement>(null);
	const panelRef = useRef<HTMLDivElement>(null);
	const inputRef = useRef<HTMLInputElement>(null);

	const setOpen = useCallback(
		(next: boolean) => {
			setOpenState(next);
			onOpenChange?.(next);
			if (!next) {
				setText("");
				setTerm("");
			}
		},
		[onOpenChange],
	);

	// Debounce typing so we don't search on every keystroke.
	useEffect(() => {
		const timer = window.setTimeout(() => {
			setTerm(text);
			setActiveIndex(0);
		}, 200);
		return () => window.clearTimeout(timer);
	}, [text]);

	// Focus the box when it opens.
	useEffect(() => {
		if (open) inputRef.current?.focus();
	}, [open]);

	// Press "/" anywhere to open search.
	useEffect(() => {
		const onKey = (event: KeyboardEvent) => {
			if (event.key !== "/" || event.metaKey || event.ctrlKey || event.altKey)
				return;
			const target = event.target as HTMLElement | null;
			if (target?.closest("input, textarea, select, [contenteditable]")) return;
			event.preventDefault();
			setOpen(true);
		};
		window.addEventListener("keydown", onKey);
		return () => window.removeEventListener("keydown", onKey);
	}, [setOpen]);

	// Click outside closes it.
	useEffect(() => {
		if (!open) return;
		const onDown = (event: MouseEvent) => {
			const target = event.target as Node;
			if (
				wrapperRef.current?.contains(target) ||
				panelRef.current?.contains(target)
			)
				return;
			// The Add dialog opens on top of the page; clicking in it must not close the search under it.
			if ((target as Element).closest?.('[role="dialog"]')) return;
			setOpen(false);
		};
		document.addEventListener("mousedown", onDown);
		return () => document.removeEventListener("mousedown", onDown);
	}, [open, setOpen]);

	const results = useSearchResults(term);
	const missingResults = useMissingResults(term);
	const missing = missingResults.data ?? [];
	const showPanel = open && term.trim().length > 0;
	const movies = (results.data?.movies ?? []).slice(0, MAX_PER_GROUP);
	const shows = (results.data?.shows ?? []).slice(0, MAX_PER_GROUP);
	const flat = [...movies, ...shows];

	const pick = (item: BaseItemDto | undefined) => {
		if (!item?.Id) return;
		setOpen(false);
		peek.open(item.Id);
	};

	const onKeyDown = (event: React.KeyboardEvent) => {
		if (event.key === "Escape") {
			event.preventDefault();
			setOpen(false);
		} else if (event.key === "ArrowDown") {
			event.preventDefault();
			setActiveIndex((i) => Math.min(i + 1, Math.max(flat.length - 1, 0)));
		} else if (event.key === "ArrowUp") {
			event.preventDefault();
			setActiveIndex((i) => Math.max(i - 1, 0));
		} else if (event.key === "Enter") {
			event.preventDefault();
			pick(flat[activeIndex]);
		}
	};

	const heading =
		"mt-1 flex h-7 items-center bg-charcoal px-3 text-lg font-extrabold text-ink";

	return (
		<>
			<div
				ref={wrapperRef}
				className={`flex h-[50px] min-w-0 items-stretch ${open ? "flex-[4_1_0%] bg-paper" : "flex-1 bg-charcoal hover:bg-glass-strong"}`}
			>
				<button
					type="button"
					aria-label={open ? "Close search" : "Search (press /)"}
					title="Search (press /)"
					onClick={() => setOpen(!open)}
					className={`flex shrink-0 cursor-pointer items-center justify-center px-4 text-2xl font-extrabold ${open ? "text-ink-dark" : "w-full text-ink"}`}
				>
					{open ? "✕" : "Search"}
				</button>
				<input
					ref={inputRef}
					type="text"
					role="combobox"
					aria-expanded={showPanel}
					aria-controls="search-results"
					aria-label="Search movies and TV shows"
					tabIndex={open ? 0 : -1}
					value={text}
					onChange={(event) => setText(event.target.value)}
					onKeyDown={onKeyDown}
					placeholder="Search movies and shows"
					autoComplete="off"
					spellCheck={false}
					className={`min-w-0 bg-transparent pr-3 text-2xl font-bold text-ink-dark outline-none placeholder:text-ink-dark/50 ${open ? "flex-1" : "hidden"}`}
				/>
			</div>

			{showPanel &&
				createPortal(
					<div
						ref={panelRef}
						id="search-results"
						className="fixed right-1 top-[58px] z-[60] max-h-[min(34rem,calc(100dvh-4.5rem))] w-[clamp(19rem,30vw,30rem)] max-w-[calc(100vw-0.5rem)] overflow-y-auto bg-canvas p-1"
					>
						{results.isError ? (
							<p className="p-3 text-sm text-ink-muted">
								Search failed. Try again in a moment.
							</p>
						) : results.isPending ? (
							<ul aria-hidden className="space-y-2 p-1">
								{Array.from({ length: 4 }, (_, i) => (
									<li key={i} className="shimmer h-16" />
								))}
							</ul>
						) : flat.length === 0 && missing.length === 0 ? (
							<p className="p-3 text-sm text-ink-muted">
								Nothing found for “{term.trim()}”.
							</p>
						) : (
							<div
								className={
									results.isPlaceholderData
										? "opacity-60 transition-opacity"
										: "transition-opacity"
								}
							>
								{movies.length > 0 && (
									<section>
										<h2 className={heading}>Movies</h2>
										<ul>
											{movies.map((item, i) => (
												<Row
													key={item.Id}
													item={item}
													active={activeIndex === i}
													onPick={() => pick(item)}
													onHover={() => setActiveIndex(i)}
												/>
											))}
										</ul>
									</section>
								)}
								{shows.length > 0 && (
									<section>
										<h2 className={heading}>TV Shows</h2>
										<ul>
											{shows.map((item, i) => (
												<Row
													key={item.Id}
													item={item}
													active={activeIndex === movies.length + i}
													onPick={() => pick(item)}
													onHover={() => setActiveIndex(movies.length + i)}
												/>
											))}
										</ul>
									</section>
								)}
								{missing.length > 0 && (
									<section>
										<h2 className={heading}>Not in your library</h2>
										<ul>
											{missing.map((title) => (
												<MissingRow
													key={`${title.kind}:${title.id}`}
													title={title}
													onPick={(picked) => {
														setOpen(false);
														peek.open(tmdbPeekId(picked.kind, picked.id));
													}}
												/>
											))}
										</ul>
									</section>
								)}
							</div>
						)}
					</div>,
					document.body,
				)}
		</>
	);
}
