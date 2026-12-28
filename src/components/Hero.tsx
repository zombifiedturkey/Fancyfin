import { Aurora } from "./Aurora";

type HeroProps = {
	/** Small line above the headline. */
	eyebrow?: string;
};

/** Shown when there is nothing to feature: an empty library, or the request failed. */
export function Hero({ eyebrow = "A client for Jellyfin" }: HeroProps) {
	return (
		<section className="relative isolate mx-1 flex min-h-[40dvh] items-end overflow-hidden bg-ocean">
			<Aurora className="bg-ocean" />
			<div className="w-full px-5 pb-8 pt-8">
				<p className="mb-3 text-xl font-extrabold text-ice">{eyebrow}</p>
				<h1 className="max-w-3xl text-6xl font-extrabold leading-none text-ink sm:text-8xl">
					Your library.
				</h1>
				<p className="mt-4 max-w-xl text-xl font-medium text-ice">
					Add something to your server and it shows up here.
				</p>
			</div>
		</section>
	);
}
