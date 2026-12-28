import { Link, Navigate, useParams } from "@tanstack/react-router";
import { btnPrimary } from "../components/blocks";
import { EpisodeList } from "../components/EpisodeList";
import { HeroSkeleton } from "../components/FeaturedHero";
import { ItemActions } from "../components/ItemActions";
import { factsFor, ItemDetails } from "../components/ItemDetails";
import { MediaShelf } from "../components/MediaShelf";
import { PeopleShelf } from "../components/PeopleShelf";
import { TitleHero } from "../components/TitleHero";
import { backdropImage } from "../lib/images";
import { castOf } from "../lib/item-info";
import { useItem, useSimilarItems } from "../lib/item-queries";

function NotFound() {
	return (
		<div className="p-1">
			<div className="bg-ocean p-5">
				<h1 className="text-5xl font-extrabold leading-none text-ink">
					We couldn't find that title
				</h1>
				<p className="mt-3 text-xl font-bold text-ice">
					It may have been removed from your library.
				</p>
				<Link to="/movies" className={`${btnPrimary} mt-5`}>
					Back to Movies
				</Link>
			</div>
		</div>
	);
}

function ItemView({ itemId }: { itemId: string }) {
	const item = useItem(itemId);
	const type = item.data?.Type;
	const similar = useSimilarItems(
		itemId,
		type === "Movie" || type === "Series",
	);

	if (item.isPending) return <HeroSkeleton />;
	const data = item.data;
	if (!data) return <NotFound />;

	// Season pages are just a view of their show.
	if (data.Type === "Season" && data.SeriesId) {
		return <Navigate to="/item/$id" params={{ id: data.SeriesId }} replace />;
	}

	const isEpisode = data.Type === "Episode";
	const backdrop = backdropImage(data, 1920);
	const facts = factsFor(data);
	const scores = [
		...(data.CriticRating
			? [{ label: "Critics", value: `${Math.round(data.CriticRating)}%` }]
			: []),
		...(data.CommunityRating
			? [{ label: "Community", value: `★ ${data.CommunityRating.toFixed(1)}` }]
			: []),
	];

	return (
		<div className="pb-24">
			<TitleHero
				kicker={
					isEpisode && data.SeriesId ? (
						<Link
							to="/item/$id"
							params={{ id: data.SeriesId }}
							className="hover:underline"
						>
							{data.SeriesName}
						</Link>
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

			{data.Type === "Series" && <EpisodeList seriesId={data.Id ?? itemId} />}
			{isEpisode && data.SeriesId && (
				<EpisodeList
					seriesId={data.SeriesId}
					seasonId={data.SeasonId}
					currentEpisodeId={data.Id}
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

export function ItemPage() {
	const { id = "" } = useParams({ strict: false });
	// Keyed so moving from one title to another starts fresh.
	return <ItemView key={id} itemId={id} />;
}
