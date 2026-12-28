import { Navigate } from "@tanstack/react-router";
import { formatRuntime } from "../lib/format";
import { formatReleaseDate } from "../lib/release";
import { type TmdbKind, type TmdbTitle, tmdbImage } from "../lib/tmdb";
import type { TmdbDetail } from "../lib/tmdb-detail";
import { useOwnedId, useTmdbDetail } from "../lib/tmdb-detail-queries";
import { AddToArrButton } from "./AddToArrButton";
import { tileColor } from "./blocks";
import { cardWidth } from "./MediaCard";
import { PanelSkeleton } from "./PeekParts";
import { PersonView, personSlot } from "./PeopleShelf";
import { ReleasePill } from "./ReleaseLine";
import { Shelf } from "./Shelf";
import { SectionTitle, TitleHero } from "./TitleHero";
import { TmdbCard } from "./TmdbCard";

/** The facts shown as chips under the title. */
function factsFor(detail: TmdbDetail): string[] {
	const parts: string[] = [];
	if (detail.year) parts.push(String(detail.year));
	if (detail.certification) parts.push(detail.certification);
	if (detail.kind === "tv" && detail.seasons) {
		parts.push(detail.seasons === 1 ? "1 season" : `${detail.seasons} seasons`);
	}
	const runtime = formatRuntime(detail.runtime);
	if (runtime)
		parts.push(detail.kind === "tv" ? `${runtime} episodes` : runtime);
	return parts;
}

function asTitle(detail: TmdbDetail): TmdbTitle {
	return {
		id: detail.id,
		kind: detail.kind,
		title: detail.title,
		overview: detail.overview,
		backdrop: detail.backdrop ?? "",
		poster: detail.poster,
		year: detail.year,
		rating: detail.rating,
		popularity: 0,
	};
}

/** Creators or director, studio, genres and the like, laid out like the library's Details. */
function Details({ detail }: { detail: TmdbDetail }) {
	const entries: { label: string; value: string }[] = [];
	const add = (label: string, values: (string | undefined)[]) => {
		const present = values.filter((value): value is string => Boolean(value));
		if (present.length > 0) entries.push({ label, value: present.join(", ") });
	};
	add(detail.kind === "tv" ? "Created by" : "Director", detail.makers);
	add(detail.kind === "tv" ? "Network" : "Studio", detail.studios);
	add("Genres", detail.genres);
	add("Status", [detail.status]);
	add("Release date", [
		detail.date ? formatReleaseDate(Date.parse(detail.date)) : undefined,
	]);
	if (detail.kind === "tv" && detail.episodes) {
		add("Episodes", [String(detail.episodes)]);
	}
	add("Language", [detail.language]);

	return (
		<section className="mt-1" aria-label="Details">
			<SectionTitle>Details</SectionTitle>
			<dl className="mt-1 grid gap-1 px-1 sm:grid-cols-2 lg:grid-cols-4">
				{entries.map((entry, i) => {
					const color = tileColor(i);
					return (
						<div key={entry.label} className={`px-3 py-2 ${color.bg}`}>
							<dt className={`text-lg font-bold ${color.sub}`}>
								{entry.label}
							</dt>
							<dd
								className={`text-xl font-extrabold leading-tight ${color.fg}`}
							>
								{entry.value}
							</dd>
						</div>
					);
				})}
				<div className="bg-charcoal px-3 py-2">
					<dt className="text-lg font-bold text-ink-muted">More information</dt>
					<dd className="text-xl font-extrabold leading-tight">
						<a
							href={`https://www.themoviedb.org/${detail.kind}/${detail.id}`}
							target="_blank"
							rel="noopener noreferrer"
							className="text-warn hover:underline"
						>
							The Movie Database ↗
						</a>
					</dd>
				</div>
			</dl>
		</section>
	);
}

/**
 * The floating panel's contents for a title the library doesn't have: the same layout as a library
 * title, filled from TMDB, with the Radarr or Sonarr button where Play would be.
 */
export function TmdbPeekContent({ kind, id }: { kind: TmdbKind; id: number }) {
	const owned = useOwnedId(kind, id);
	const query = useTmdbDetail(kind, id);

	if (owned.isPending || query.isPending) return <PanelSkeleton />;

	// The library has it after all (for instance from a "More like this" row): open the real panel.
	if (owned.data) {
		const itemId = owned.data;
		return (
			<Navigate
				to="."
				search={
					((prev: Record<string, unknown>) => ({
						...prev,
						peek: itemId,
					})) as never
				}
				replace
			/>
		);
	}

	const detail = query.data;
	if (!detail) {
		return (
			<p className="m-1 bg-charcoal p-3 text-xl font-bold text-ink-muted">
				We couldn't load that title from TMDB.
			</p>
		);
	}

	const title = asTitle(detail);
	const backdrop = detail.backdrop
		? tmdbImage(detail.backdrop, "w1280")
		: undefined;
	const facts = [...factsFor(detail), ...detail.genres.slice(0, 3)];

	return (
		<>
			<TitleHero
				kicker={`${kind === "tv" ? "TV series" : "Movie"} · Not on server`}
				title={detail.title}
				facts={facts}
				tagline={detail.tagline || undefined}
				overview={detail.overview}
				scores={
					detail.rating
						? [{ label: "TMDB", value: `★ ${detail.rating.toFixed(1)}` }]
						: undefined
				}
				extra={detail.release && <ReleasePill release={detail.release} />}
				picture={backdrop}
			>
				<AddToArrButton title={title} variant="hero" />
			</TitleHero>

			<div className="pb-4">
				<div>
					{detail.cast.length > 0 && (
						<Shelf title="Cast">
							{detail.cast.map((person, i) => (
								<li key={`${person.id}:${person.role}`} className={personSlot}>
									<PersonView
										index={i}
										name={person.name}
										role={person.role}
										src={
											person.photo ? tmdbImage(person.photo, "w342") : undefined
										}
									/>
								</li>
							))}
						</Shelf>
					)}
					{detail.related.length > 0 && (
						<Shelf title="More like this">
							{detail.related.map((related) => (
								<li
									key={`${related.kind}:${related.id}`}
									className={`${cardWidth.poster} shrink-0`}
								>
									<TmdbCard title={related} />
								</li>
							))}
						</Shelf>
					)}
				</div>

				<Details detail={detail} />
			</div>
		</>
	);
}
