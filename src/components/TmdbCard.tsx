import { usePeek } from "../lib/peek";
import { type TmdbTitle, tmdbImage } from "../lib/tmdb";
import { tmdbPeekId } from "../lib/tmdb-detail";
import { AddToArrButton } from "./AddToArrButton";
import { FadeImage } from "./FadeImage";

/**
 * A poster for a title the library doesn't have. Clicking it opens the same floating panel as any
 * other title, with the details from TMDB, and there is an Add button under it.
 */
export function TmdbCard({ title }: { title: TmdbTitle }) {
	const peek = usePeek();
	return (
		<div>
			<button
				type="button"
				onClick={() => peek.open(tmdbPeekId(title.kind, title.id))}
				className="block w-full cursor-pointer text-left outline-4 outline-offset-0 outline-transparent hover:outline-tomato"
			>
				<div className="relative aspect-[2/3] overflow-hidden bg-soot">
					<span
						aria-hidden
						className="absolute inset-0 flex items-end p-3 text-2xl font-extrabold leading-none text-ink/40"
					>
						{title.title}
					</span>
					{title.poster && (
						<FadeImage
							key={title.poster}
							src={tmdbImage(title.poster, "w342")}
							alt=""
							className="absolute inset-0 size-full object-cover"
						/>
					)}
					<span className="absolute left-1 top-1 bg-ink-dark px-2 text-lg font-extrabold text-ink">
						{title.kind === "tv" ? "Series" : "Movie"}
					</span>
				</div>
				<div className="mt-1 min-h-14 bg-charcoal px-3 py-1.5">
					<p className="truncate text-xl font-extrabold leading-tight text-ink">
						{title.title}
					</p>
					<p className="truncate text-base font-bold leading-tight text-warn">
						{title.year ? `${title.year} · ` : ""}Not on server
					</p>
				</div>
			</button>
			<div className="mt-1">
				<AddToArrButton title={title} variant="card" />
			</div>
		</div>
	);
}
