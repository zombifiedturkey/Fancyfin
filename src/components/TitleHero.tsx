import type { ReactNode } from "react";
import { FadeImage } from "./FadeImage";

/** A small coloured fact block: a label over a value. */
export function Score({ label, value }: { label: string; value: string }) {
	return (
		<div className="bg-ember px-3 py-1">
			<p className="text-base font-bold leading-none text-ice">{label}</p>
			<p className="text-3xl font-extrabold leading-tight text-ink">{value}</p>
		</div>
	);
}

/**
 * The top of a title page or panel: an ocean block with the name, facts and description beside a
 * 16:9 picture, with the action buttons along the bottom of the block.
 */
export function TitleHero({
	kicker,
	title,
	facts,
	tagline,
	overview,
	scores,
	extra,
	picture,
	children,
}: {
	kicker: ReactNode;
	title: string;
	facts: string[];
	tagline?: string;
	overview?: string | null;
	scores?: { label: string; value: string }[];
	extra?: ReactNode;
	picture?: string;
	children?: ReactNode;
}) {
	return (
		<section className="grid gap-1 p-1 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
			<div className="order-2 flex min-h-[20rem] flex-col justify-between bg-ocean p-5 lg:order-1">
				<div>
					<p className="text-xl font-extrabold text-ice">{kicker}</p>
					<h1 className="mt-1 text-5xl font-extrabold leading-[0.95] text-ink sm:text-7xl">
						{title}
					</h1>
					{facts.length > 0 && (
						<p className="mt-3 text-2xl font-bold text-ice">
							{facts.join("  ·  ")}
						</p>
					)}
					{tagline && (
						<p className="mt-2 text-xl font-bold text-paper">{tagline}</p>
					)}
					{extra}
					{scores && scores.length > 0 && (
						<div className="mt-3 flex flex-wrap gap-1">
							{scores.map((score) => (
								<Score key={score.label} {...score} />
							))}
						</div>
					)}
					{overview && (
						<p className="mt-3 max-w-2xl text-xl font-medium leading-snug text-mist">
							{overview}
						</p>
					)}
				</div>
				{children && (
					<div className="mt-5 flex flex-wrap items-center gap-1">
						{children}
					</div>
				)}
			</div>

			<div className="relative order-1 aspect-video overflow-hidden bg-soot lg:order-2">
				{picture && (
					<FadeImage
						key={picture}
						src={picture}
						loading="eager"
						className="absolute inset-0 size-full object-cover object-top"
					/>
				)}
			</div>
		</section>
	);
}

/** A full-width title block for a section of a title page. */
export function SectionTitle({ children }: { children: ReactNode }) {
	return (
		<h2 className="mx-1 mt-1 flex h-8 items-center bg-charcoal px-3 text-xl font-extrabold text-ink">
			{children}
		</h2>
	);
}
