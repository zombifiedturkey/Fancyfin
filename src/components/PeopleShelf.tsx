import type { BaseItemPerson } from "@jellyfin/sdk/lib/generated-client/models/base-item-person";
import { imageUrl } from "../lib/images";
import { tileColor } from "./blocks";
import { FadeImage } from "./FadeImage";
import { Shelf } from "./Shelf";

function initials(name: string): string {
	const parts = name.trim().split(/\s+/);
	const first = parts[0]?.[0] ?? "?";
	const last = parts.length > 1 ? (parts[parts.length - 1]?.[0] ?? "") : "";
	return (first + last).toUpperCase();
}

/** One cast member: a photo (or their initials) with a coloured block for the name and role. */
export function PersonView({
	name,
	role,
	src,
	index = 0,
}: {
	name: string;
	role?: string;
	src?: string;
	index?: number;
}) {
	const color = tileColor(index);
	return (
		<div>
			<div className="relative aspect-[2/3] overflow-hidden bg-soot">
				<span
					aria-hidden
					className="absolute inset-0 flex items-center justify-center text-5xl font-extrabold text-ink/40"
				>
					{initials(name)}
				</span>
				{src && (
					<FadeImage
						key={src}
						src={src}
						className="absolute inset-0 size-full object-cover"
					/>
				)}
			</div>
			<div className={`mt-1 min-h-14 px-3 py-1.5 ${color.bg}`}>
				<p
					className={`truncate text-xl font-extrabold leading-tight ${color.fg}`}
				>
					{name}
				</p>
				{role && (
					<p
						className={`truncate text-base font-bold leading-tight ${color.sub}`}
					>
						{role}
					</p>
				)}
			</div>
		</div>
	);
}

/** The width of a cast member's slot in a shelf: a whole number of tiles edge to edge. */
export const personSlot =
	"w-[calc((100cqw-8px-8px)/3)] shrink-0 sm:w-[calc((100cqw-8px-12px)/4)] lg:w-[calc((100cqw-8px-28px)/8)]";

function PersonCard({
	person,
	index,
}: {
	person: BaseItemPerson;
	index: number;
}) {
	const src =
		person.Id && person.PrimaryImageTag
			? imageUrl(person.Id, "Primary", {
					tag: person.PrimaryImageTag,
					maxWidth: 300,
				})
			: undefined;
	return (
		<PersonView
			name={person.Name ?? ""}
			role={person.Role ?? undefined}
			src={src}
			index={index}
		/>
	);
}

/** A row of cast members with their photos. */
export function PeopleShelf({
	title,
	people,
}: {
	title: string;
	people: BaseItemPerson[];
}) {
	if (people.length === 0) return null;
	return (
		<Shelf title={title}>
			{people.map((person, i) => (
				<li key={`${person.Id}:${person.Role}`} className={personSlot}>
					<PersonCard person={person} index={i} />
				</li>
			))}
		</Shelf>
	);
}
