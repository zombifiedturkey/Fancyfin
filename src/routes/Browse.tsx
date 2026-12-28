import { useParams } from "@tanstack/react-router";
import { rowTitle } from "../components/blocks";
import { FeaturedHero, HeroSkeleton } from "../components/FeaturedHero";
import { KindNav } from "../components/KindNav";
import { LibraryGrid } from "../components/LibraryGrid";
import { MediaShelf } from "../components/MediaShelf";
import { useFeatured } from "../lib/featured-queries";
import {
	LIBRARY_COPY,
	type LibraryKind,
	SHELVES,
	type ShelfKey,
	type ShelfSpec,
} from "../lib/library";
import { useResumeItems, useShelf } from "../lib/queries";

function Shelf({
	kind,
	spec,
	genre,
	title,
}: {
	kind: LibraryKind;
	spec: ShelfSpec;
	genre?: string;
	title?: string;
}) {
	const shelf = useShelf(kind, spec, genre);
	return (
		<MediaShelf
			title={title ?? spec.label}
			variant="poster"
			items={shelf.data}
			isLoading={shelf.isPending}
			isError={shelf.isError}
		/>
	);
}

/** The carousel at the top of a browse page, or a plain title block if there's nothing to feature. */
function BrowseHero({ kind, genre }: { kind: LibraryKind; genre?: string }) {
	const copy = LIBRARY_COPY[kind];
	const featured = useFeatured({ kind, genre });

	if (featured.isPending) return <HeroSkeleton />;
	if (featured.data && featured.data.length > 0) {
		return (
			<FeaturedHero
				entries={featured.data}
				eyebrow={genre ? `${genre} ${copy.noun}s` : `New in ${copy.title}`}
			/>
		);
	}
	return (
		<div className="mx-1 bg-ocean p-5">
			<h1 className="text-6xl font-extrabold leading-none text-ink">
				{genre ?? copy.title}
			</h1>
		</div>
	);
}

/** The Browse / Library / Genres bar, then the hero. */
function PageTop({ kind, genre }: { kind: LibraryKind; genre?: string }) {
	return (
		<div>
			<div className="px-1 pb-1">
				<KindNav kind={kind} genre={genre} />
			</div>
			<BrowseHero kind={kind} genre={genre} />
		</div>
	);
}

const PRESETS: ShelfKey[] = ["recent", "released", "rated"];

function Browse({ kind }: { kind: LibraryKind }) {
	const copy = LIBRARY_COPY[kind];
	const resume = useResumeItems();
	const hasResume = (resume.data ?? []).some(
		(item) => (kind === "movies") === (item.Type === "Movie"),
	);

	return (
		<>
			<PageTop kind={kind} />
			<div className="mt-1 pb-24">
				<Shelf kind={kind} spec={SHELVES.recent} />
				{hasResume && (
					<MediaShelf
						title="Continue watching"
						variant="landscape"
						isLoading={false}
						isError={false}
						items={(resume.data ?? []).filter(
							(item) => (kind === "movies") === (item.Type === "Movie"),
						)}
					/>
				)}
				<Shelf kind={kind} spec={SHELVES.rated} title="Popular" />
				<section className="mt-1">
					<h2 className={`${rowTitle} mx-1`}>All {copy.noun}s</h2>
					<div className="mt-1 px-1">
						<LibraryGrid kind={kind} />
					</div>
				</section>
			</div>
		</>
	);
}

function GenrePage({ kind, genre }: { kind: LibraryKind; genre: string }) {
	const copy = LIBRARY_COPY[kind];

	return (
		<>
			<PageTop kind={kind} genre={genre} />
			<div className="mt-1 pb-24">
				{PRESETS.map((key) => (
					<Shelf
						key={key}
						kind={kind}
						spec={SHELVES[key]}
						genre={genre}
						title={`${SHELVES[key].label} in ${genre}`}
					/>
				))}
				<section className="mt-1">
					<h2 className={`${rowTitle} mx-1`}>
						All {genre} {copy.noun}s
					</h2>
					<div className="mt-1 px-1">
						<LibraryGrid kind={kind} fixedGenre={genre} />
					</div>
				</section>
			</div>
		</>
	);
}

// Keyed so React never carries state from one page to another.
export function MoviesBrowsePage() {
	return <Browse key="movies" kind="movies" />;
}

export function ShowsBrowsePage() {
	return <Browse key="shows" kind="shows" />;
}

export function MoviesGenrePage() {
	const { genre = "" } = useParams({ strict: false });
	return <GenrePage key={`movies:${genre}`} kind="movies" genre={genre} />;
}

export function ShowsGenrePage() {
	const { genre = "" } = useParams({ strict: false });
	return <GenrePage key={`shows:${genre}`} kind="shows" genre={genre} />;
}
