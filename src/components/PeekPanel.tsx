import { Link, Navigate, useSearch } from "@tanstack/react-router";
import { AnimatePresence, motion } from "motion/react";
import { useEffect } from "react";
import { backdropImage } from "../lib/images";
import { castOf } from "../lib/item-info";
import { useItem, useSimilarItems } from "../lib/item-queries";
import { usePeek } from "../lib/peek";
import { useMotionReduced } from "../lib/settings";
import { parseTmdbPeekId } from "../lib/tmdb-detail";
import { EpisodeList } from "./EpisodeList";
import { ItemActions } from "./ItemActions";
import { factsFor, ItemDetails } from "./ItemDetails";
import { MediaShelf } from "./MediaShelf";
import { PanelSkeleton } from "./PeekParts";
import { PeopleShelf } from "./PeopleShelf";
import { TitleHero } from "./TitleHero";
import { TmdbPeekContent } from "./TmdbPeekContent";

function PanelContent({ itemId }: { itemId: string }) {
	const peek = usePeek();
	const item = useItem(itemId);
	const type = item.data?.Type;
	const similar = useSimilarItems(
		itemId,
		type === "Movie" || type === "Series",
	);

	if (item.isPending) return <PanelSkeleton />;
	const data = item.data;
	if (!data) {
		return (
			<p className="m-1 bg-charcoal p-3 text-xl font-bold text-ink-muted">
				We couldn't find that title.
			</p>
		);
	}

	// A season is just a view of its show.
	if (data.Type === "Season" && data.SeriesId) {
		const seriesId = data.SeriesId;
		return (
			<Navigate
				to="."
				search={
					((prev: Record<string, unknown>) => ({
						...prev,
						peek: seriesId,
					})) as never
				}
				replace
			/>
		);
	}

	const isEpisode = data.Type === "Episode";
	const backdrop = backdropImage(data, 1600);
	const facts = [...factsFor(data), ...(data.Genres ?? []).slice(0, 3)];
	const scores = [
		...(data.CriticRating
			? [{ label: "Critics", value: `${Math.round(data.CriticRating)}%` }]
			: []),
		...(data.CommunityRating
			? [{ label: "Community", value: `★ ${data.CommunityRating.toFixed(1)}` }]
			: []),
	];

	return (
		<div className="pb-4">
			<TitleHero
				kicker={
					isEpisode && data.SeriesId ? (
						<button
							type="button"
							onClick={() => data.SeriesId && peek.open(data.SeriesId)}
							className="cursor-pointer hover:underline"
						>
							{data.SeriesName}
						</button>
					) : data.Type === "Series" ? (
						"TV Series"
					) : (
						"Movie"
					)
				}
				title={data.Name ?? ""}
				facts={facts}
				tagline={data.Taglines?.[0]}
				overview={data.Overview}
				scores={scores}
				picture={backdrop}
			>
				<ItemActions item={data} itemId={itemId} />
			</TitleHero>

			{data.Type === "Series" && (
				<EpisodeList seriesId={data.Id ?? itemId} onOpen={peek.open} />
			)}
			{isEpisode && data.SeriesId && (
				<EpisodeList
					seriesId={data.SeriesId}
					seasonId={data.SeasonId}
					currentEpisodeId={data.Id}
					onOpen={peek.open}
				/>
			)}

			<PeopleShelf title="Cast" people={castOf(data)} />
			{(type === "Movie" || type === "Series") && (
				<MediaShelf
					title="More like this"
					variant="poster"
					items={similar.data}
					isLoading={similar.isPending}
					isError={similar.isError}
				/>
			)}

			<ItemDetails item={data} />
		</div>
	);
}

function PeekPanel({ itemId }: { itemId: string }) {
	const { close } = usePeek();
	// A title the library doesn't have is shown from TMDB, in the same panel.
	const tmdb = parseTmdbPeekId(itemId);
	const reduceMotion = useMotionReduced();
	const duration = reduceMotion ? 0 : 0.28;

	// Lock the page behind the panel, and let Escape close it.
	useEffect(() => {
		const previous = document.body.style.overflow;
		document.body.style.overflow = "hidden";
		const onKeyDown = (event: KeyboardEvent) => {
			if (event.key === "Escape") close();
		};
		window.addEventListener("keydown", onKeyDown);
		return () => {
			document.body.style.overflow = previous;
			window.removeEventListener("keydown", onKeyDown);
		};
	}, [close]);

	return (
		<>
			<motion.div
				aria-hidden
				className="fixed inset-0 z-[60] bg-canvas/85"
				initial={{ opacity: 0 }}
				animate={{ opacity: 1 }}
				exit={{ opacity: 0 }}
				transition={{ duration }}
				onClick={close}
			/>

			{/* A flat panel with a small margin so the page shows around it. */}
			<motion.div
				role="dialog"
				aria-modal="true"
				aria-label="Title details"
				className="fixed inset-1 z-[61] overflow-hidden bg-canvas sm:inset-2 lg:inset-4"
				initial={{ opacity: 0 }}
				animate={{ opacity: 1 }}
				exit={{ opacity: 0 }}
				transition={{ duration }}
			>
				<div className="absolute right-2 top-2 z-20 flex gap-1">
					{!tmdb && (
						<Link
							to="/item/$id"
							params={{ id: itemId }}
							aria-label="Open full page"
							title="Open full page"
							className="flex h-10 items-center bg-ink px-4 text-xl font-extrabold text-ember transition-colors hover:bg-paper"
						>
							Full page ↗
						</Link>
					)}
					<button
						type="button"
						aria-label="Close"
						onClick={close}
						className="flex h-10 cursor-pointer items-center bg-tomato px-4 text-xl font-extrabold text-ember transition-colors hover:bg-warn"
					>
						Close ✕
					</button>
				</div>

				{/* Keyed so each title opens scrolled to the top. */}
				<div
					key={itemId}
					className="h-full overflow-y-auto overscroll-contain pt-14"
				>
					{tmdb ? (
						<TmdbPeekContent kind={tmdb.kind} id={tmdb.id} />
					) : (
						<PanelContent itemId={itemId} />
					)}
				</div>
			</motion.div>
		</>
	);
}

/** Shows the floating panel whenever the address has ?peek=<id>. */
export function PeekHost() {
	const search = useSearch({ strict: false }) as { peek?: unknown };
	const peek = typeof search.peek === "string" ? search.peek : undefined;

	return (
		<AnimatePresence>
			{peek && <PeekPanel key="peek" itemId={peek} />}
		</AnimatePresence>
	);
}
