import type { BaseItemDto } from "@jellyfin/sdk/lib/generated-client/models/base-item-dto";
import { clampPercent, landscapeSubtitle } from "../lib/format";
import { landscapeImage, posterImage } from "../lib/images";
import { usePeek } from "../lib/peek";
import { tileColor } from "./blocks";
import { FadeImage } from "./FadeImage";

type MediaCardProps = {
	item: BaseItemDto;
	/** Portrait poster (2:3) or wide still (16:9). */
	variant: "poster" | "landscape";
	/** Which colour in the rotation the name block takes. */
	index?: number;
	/** Override what clicking does. By default a card opens the title's floating panel. */
	onSelect?: (item: BaseItemDto) => void;
};

/**
 * Tile widths per variant, filled so a row shows a whole number of tiles edge to edge with 4px gaps.
 * They measure the row's own width (100cqw), so they work inside the floating panel too.
 */
export const cardWidth = {
	poster:
		"w-[calc((100cqw-8px-4px)/2)] sm:w-[calc((100cqw-8px-12px)/4)] lg:w-[calc((100cqw-8px-20px)/6)] 2xl:w-[calc((100cqw-8px-28px)/8)]",
	landscape:
		"w-[calc((100cqw-8px)*0.8)] sm:w-[calc((100cqw-8px-4px)/2)] lg:w-[calc((100cqw-8px-12px)/4)] 2xl:w-[calc((100cqw-8px-16px)/5)]",
} as const;

export function MediaCard({
	item,
	variant,
	index = 0,
	onSelect,
}: MediaCardProps) {
	const peek = usePeek();
	const isPoster = variant === "poster";
	// Episodes lead with the show's name; the episode itself goes on the second line.
	const title =
		(item.Type === "Episode" ? item.SeriesName : item.Name) ??
		item.Name ??
		"Untitled";
	const subtitle = isPoster
		? item.ProductionYear
			? String(item.ProductionYear)
			: undefined
		: landscapeSubtitle(item);

	const src = isPoster ? posterImage(item, 400) : landscapeImage(item, 640);
	const color = tileColor(index);

	const unplayed =
		item.Type === "Series" ? (item.UserData?.UnplayedItemCount ?? 0) : 0;
	const progress = isPoster ? 0 : clampPercent(item.UserData?.PlayedPercentage);

	return (
		<button
			type="button"
			onClick={() => {
				if (onSelect) onSelect(item);
				else if (item.Id) peek.open(item.Id);
			}}
			className="block w-full cursor-pointer text-left outline-4 outline-offset-0 outline-transparent hover:outline-tomato"
		>
			<div
				className={`relative overflow-hidden bg-soot ${
					isPoster ? "aspect-[2/3]" : "aspect-video"
				}`}
			>
				{/* Shown when there's no picture, or while it loads */}
				<span
					aria-hidden
					className="absolute inset-0 flex items-end p-3 text-2xl font-extrabold leading-none text-ink/40"
				>
					{title}
				</span>
				{src && (
					<FadeImage
						key={src}
						src={src}
						className="absolute inset-0 size-full object-cover"
					/>
				)}

				{unplayed > 0 && (
					<span className="absolute right-1 top-1 bg-tomato px-2 text-lg font-extrabold text-ember">
						{unplayed}
					</span>
				)}

				{progress > 0 && (
					<div className="absolute inset-x-0 bottom-0 h-1.5 bg-ink-dark">
						<div
							className="h-full bg-tomato"
							style={{ width: `${progress}%` }}
						/>
					</div>
				)}
			</div>

			<div className={`mt-1 min-h-14 px-3 py-1.5 ${color.bg}`}>
				<p
					className={`truncate text-xl font-extrabold leading-tight ${color.fg}`}
				>
					{title}
				</p>
				{subtitle && (
					<p
						className={`truncate text-base font-bold leading-tight ${color.sub}`}
					>
						{subtitle}
					</p>
				)}
			</div>
		</button>
	);
}
