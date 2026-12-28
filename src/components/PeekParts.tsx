export { Score } from "./TitleHero";

export function PanelSkeleton() {
	return (
		<div
			className="grid gap-1 p-1 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]"
			aria-hidden
		>
			<div className="shimmer order-2 min-h-[20rem] lg:order-1" />
			<div className="shimmer order-1 aspect-video lg:order-2" />
		</div>
	);
}
