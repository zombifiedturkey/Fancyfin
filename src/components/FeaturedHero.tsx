import type { BaseItemDto } from "@jellyfin/sdk/lib/generated-client/models/base-item-dto";
import { AnimatePresence, motion } from "motion/react";
import { useEffect, useState } from "react";
import { arrForKind, useArrAvailability } from "../lib/arr-queries";
import type { FeaturedEntry } from "../lib/featured";
import { formatRuntime, ticksToMinutes } from "../lib/format";
import { backdropImage } from "../lib/images";
import { usePeek } from "../lib/peek";
import { updateSettings, useMotionReduced, useSettings } from "../lib/settings";
import { tmdbImage, useTmdbEnabled } from "../lib/tmdb";
import { tmdbPeekId } from "../lib/tmdb-detail";
import { AddToArrButton } from "./AddToArrButton";
import { btnBlock, btnPrimary } from "./blocks";
import { Switch } from "./controls";
import { FadeImage } from "./FadeImage";
import { PlayButton } from "./PlayButton";
import { GenreLine, ReleaseLine } from "./ReleaseLine";

const SLIDE_MS = 9000;

type FeaturedHeroProps = {
	entries: FeaturedEntry[];
	eyebrow: string;
};

/** The facts shown under the title: year, rating, and runtime or season count. */
function metaFor(item: BaseItemDto): string[] {
	const parts: string[] = [];
	if (item.ProductionYear) parts.push(String(item.ProductionYear));
	if (item.OfficialRating) parts.push(item.OfficialRating);
	if (item.Type === "Series") {
		const seasons = item.ChildCount;
		if (seasons) parts.push(seasons === 1 ? "1 season" : `${seasons} seasons`);
	} else {
		const runtime = formatRuntime(ticksToMinutes(item.RunTimeTicks));
		if (runtime) parts.push(runtime);
	}
	return parts;
}

const arrowButton =
	"absolute top-1/2 z-10 flex h-14 w-10 -translate-y-1/2 cursor-pointer items-center justify-center bg-charcoal text-ink opacity-0 transition-colors hover:bg-tomato hover:text-ember focus-visible:opacity-100 group-hover/hero:opacity-100 group-focus-within/hero:opacity-100 [@media(hover:none)]:hidden";

function Chevron({ direction }: { direction: "left" | "right" }) {
	return (
		<svg
			aria-hidden
			viewBox="0 0 24 24"
			className="size-6"
			fill="none"
			stroke="currentColor"
			strokeWidth="3"
			strokeLinecap="square"
		>
			<path d={direction === "left" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} />
		</svg>
	);
}

/** Full-bleed carousel of featured titles with crossfading backdrops. */
export function FeaturedHero({ entries, eyebrow }: FeaturedHeroProps) {
	const reduceMotion = useMotionReduced();
	const settings = useSettings();
	const tmdbOn = useTmdbEnabled();
	const arr = useArrAvailability();
	const peek = usePeek();
	const [index, setIndex] = useState(0);
	const [paused, setPaused] = useState(false);
	// The Add dialog is open: don't slide away from the title it is about.
	const [dialogOpen, setDialogOpen] = useState(false);

	const count = entries.length;
	const current = entries[index % count];

	const go = (direction: -1 | 1) =>
		setIndex((i) => (i + count + direction) % count);

	useEffect(() => {
		if (count < 2 || paused || dialogOpen || reduceMotion) return;
		const timer = window.setInterval(
			() => setIndex((i) => (i + 1) % count),
			SLIDE_MS,
		);
		return () => window.clearInterval(timer);
	}, [count, paused, dialogOpen, reduceMotion]);

	if (!current) return null;

	const owned = "owned" in current ? current.owned : undefined;
	const discover = "discover" in current ? current.discover : undefined;
	const title = owned?.Name ?? discover?.title ?? "";
	const meta = owned
		? metaFor(owned)
		: [
				discover?.year ? String(discover.year) : undefined,
				discover?.rating ? `★ ${discover.rating.toFixed(1)}` : undefined,
				discover?.kind === "tv" ? "TV series" : "Movie",
			].filter((part): part is string => Boolean(part));
	const genres = (owned?.Genres ?? []).slice(0, 3);
	const overview = owned?.Overview ?? discover?.overview;
	const popularLabel =
		discover || (owned && "popular" in current && current.popular)
			? "Popular right now"
			: undefined;
	// Only worth offering when the banner can contain titles the library doesn't have.
	const showDiscoverToggle = tmdbOn && settings.featuredSource !== "recent";

	return (
		<section
			aria-roledescription="carousel"
			aria-label="Featured"
			className="group/hero px-1"
			onMouseEnter={() => setPaused(true)}
			onMouseLeave={() => setPaused(false)}
			onFocus={() => setPaused(true)}
			onBlur={() => setPaused(false)}
		>
			<div className="grid gap-1 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
				{/* The info block: ocean, with the title big and the buttons at the bottom. */}
				<div className="order-2 flex min-h-[18rem] flex-col justify-between bg-ocean p-5 lg:order-1">
					<AnimatePresence mode="wait">
						<motion.div
							key={current.key}
							initial={{ opacity: 0 }}
							animate={{ opacity: 1 }}
							exit={{ opacity: 0 }}
							transition={{ duration: reduceMotion ? 0 : 0.3 }}
						>
							<p className="text-xl font-extrabold text-ice">
								{popularLabel ?? eyebrow}
								{discover && " · Not on server"}
							</p>
							<h1 className="mt-1 text-5xl font-extrabold leading-[0.95] text-ink sm:text-7xl">
								{title}
							</h1>
							{meta.length > 0 && (
								<p className="mt-3 text-2xl font-bold text-ice">
									{meta.join("  ·  ")}
								</p>
							)}
							{discover && <ReleaseLine key={discover.id} title={discover} />}
							{genres.length > 0 && <GenreLine genres={genres} />}
							<p className="mt-3 line-clamp-4 max-w-2xl text-xl font-medium leading-snug text-mist">
								{overview}
							</p>
						</motion.div>
					</AnimatePresence>

					<div className="mt-5 flex flex-wrap items-center gap-1">
						{owned ? (
							<>
								<PlayButton item={owned} className={btnPrimary} />
								{owned.Id && (
									<button
										type="button"
										onClick={() => owned.Id && peek.open(owned.Id)}
										className={btnBlock}
									>
										More info
									</button>
								)}
							</>
						) : discover ? (
							<>
								<AddToArrButton
									title={discover}
									variant="hero"
									onDialogChange={setDialogOpen}
								/>
								<button
									type="button"
									onClick={() =>
										peek.open(tmdbPeekId(discover.kind, discover.id))
									}
									className={
										arr[arrForKind(discover.kind)] ? btnBlock : btnPrimary
									}
								>
									Details
								</button>
							</>
						) : null}
					</div>
				</div>

				{/* The picture: 16:9, backdrops stacked and crossfading. */}
				<div className="relative order-1 aspect-video overflow-hidden bg-soot lg:order-2">
					{entries.map((entry, i) => {
						const src =
							"owned" in entry
								? backdropImage(entry.owned, 1920)
								: tmdbImage(entry.discover.backdrop, "w1280");
						if (!src) return null;
						return (
							<motion.div
								key={entry.key}
								aria-hidden
								className="absolute inset-0"
								initial={false}
								animate={{ opacity: i === index % count ? 1 : 0 }}
								transition={{ duration: reduceMotion ? 0 : 0.8 }}
							>
								<FadeImage
									key={src}
									src={src}
									loading={i === 0 ? "eager" : "lazy"}
									className="size-full object-cover object-top"
								/>
							</motion.div>
						);
					})}
					{count > 1 && (
						<>
							<button
								type="button"
								aria-label="Previous"
								onClick={() => go(-1)}
								className={`${arrowButton} left-1`}
							>
								<Chevron direction="left" />
							</button>
							<button
								type="button"
								aria-label="Next"
								onClick={() => go(1)}
								className={`${arrowButton} right-1`}
							>
								<Chevron direction="right" />
							</button>
						</>
					)}
				</div>
			</div>

			{(count > 1 || showDiscoverToggle) && (
				<div className="mt-1 flex flex-wrap items-stretch gap-1">
					{count > 1 &&
						entries.map((entry, i) => (
							<button
								key={entry.key}
								type="button"
								aria-label={`Show ${"owned" in entry ? (entry.owned.Name ?? `item ${i + 1}`) : entry.discover.title}`}
								aria-current={i === index % count}
								onClick={() => setIndex(i)}
								className={`h-3 w-10 cursor-pointer ${
									i === index % count
										? "bg-tomato"
										: "bg-charcoal hover:bg-stone"
								}`}
							/>
						))}
					{showDiscoverToggle && (
						<Switch
							checked={settings.featuredDiscover}
							onChange={(featuredDiscover) =>
								updateSettings({ featuredDiscover })
							}
							className="ml-auto bg-charcoal py-1 pl-4 pr-1.5"
						>
							<span className="pr-2 text-lg font-bold">
								Show popular titles I don't have
							</span>
						</Switch>
					)}
				</div>
			)}
		</section>
	);
}

/** Same footprint as the hero, so the page doesn't jump when the featured items arrive. */
export function HeroSkeleton() {
	return (
		<section aria-hidden className="px-1">
			<div className="grid gap-1 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
				<div className="shimmer order-2 min-h-[18rem] lg:order-1" />
				<div className="shimmer order-1 aspect-video lg:order-2" />
			</div>
		</section>
	);
}
