import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { ARR_LABEL } from "../lib/arr";
import { useArrPrefs } from "../lib/arr-prefs";
import {
	arrForKind,
	describeArrError,
	quickAdd,
	useArrAdded,
	useArrAvailable,
} from "../lib/arr-queries";
import type { TmdbTitle } from "../lib/tmdb";
import { AddToArrDialog } from "./AddToArrDialog";

const styles = {
	hero: "inline-flex h-11 cursor-pointer items-center gap-2 bg-ink px-6 text-xl font-extrabold text-ember transition-colors hover:bg-paper disabled:cursor-default disabled:opacity-60",
	row: "flex h-8 shrink-0 cursor-pointer items-center gap-1.5 bg-charcoal px-3 text-lg font-extrabold text-ink transition-colors hover:bg-glass-strong disabled:cursor-default disabled:opacity-70",
	card: "flex h-9 w-full cursor-pointer items-center justify-center gap-1.5 bg-charcoal px-3 text-lg font-extrabold text-ink transition-colors hover:bg-glass-strong disabled:cursor-default disabled:opacity-70",
} as const;

/** A teal block with a tick: the title is already in Radarr or Sonarr. */
const addedStyles = {
	hero: "inline-flex h-11 items-center gap-2 bg-teal px-6 text-xl font-extrabold text-mist",
	row: "flex h-8 shrink-0 items-center gap-1.5 bg-teal px-3 text-lg font-extrabold text-mist",
	card: "flex h-9 w-full items-center justify-center gap-1.5 bg-teal px-3 text-lg font-extrabold text-mist",
} as const;

type AddToArrButtonProps = {
	title: TmdbTitle;
	variant: "hero" | "card" | "row";
	/** Told when the Add dialog opens or closes, so a carousel can stop moving while it's open. */
	onDialogChange?: (open: boolean) => void;
};

function Icon({ kind }: { kind: "plus" | "check" }) {
	return (
		<svg
			aria-hidden
			viewBox="0 0 24 24"
			className="size-4 shrink-0"
			fill="none"
			stroke="currentColor"
			strokeWidth="2.5"
			strokeLinecap="round"
			strokeLinejoin="round"
		>
			<path
				d={kind === "plus" ? "M12 5v14M5 12h14" : "M5 12.5l4.5 4.5L19 7.5"}
			/>
		</svg>
	);
}

function AddButton({ title, variant, onDialogChange }: AddToArrButtonProps) {
	const queryClient = useQueryClient();
	const app = arrForKind(title.kind);
	const label = ARR_LABEL[app];
	const prefs = useArrPrefs()[app];
	const added = useArrAdded(title);

	const [open, setOpen] = useState(false);
	const [notice, setNotice] = useState<string>();
	const [busy, setBusy] = useState(false);

	useEffect(() => {
		onDialogChange?.(open);
		return () => onDialogChange?.(false);
	}, [open, onDialogChange]);

	if (added) {
		return (
			<span className={addedStyles[variant]}>
				<Icon kind="check" />
				{added === "added" ? `Added to ${label}` : `Already in ${label}`}
			</span>
		);
	}

	const click = () => {
		setNotice(undefined);
		if (!prefs.skip) {
			setOpen(true);
			return;
		}
		// "Skip this window" is on: add with the saved settings. If that can't be done safely,
		// show the window with the reason instead.
		setBusy(true);
		quickAdd(queryClient, title)
			.catch((error: unknown) => {
				setNotice(describeArrError(error));
				setOpen(true);
			})
			.finally(() => setBusy(false));
	};

	return (
		<>
			<button
				type="button"
				onClick={click}
				disabled={busy}
				className={styles[variant]}
			>
				<Icon kind="plus" />
				{busy ? "Adding…" : variant === "row" ? "Add" : `Add to ${label}`}
			</button>
			{open && (
				<AddToArrDialog
					title={title}
					notice={notice}
					onClose={() => setOpen(false)}
				/>
			)}
		</>
	);
}

/**
 * "Add to Radarr" (movies) or "Add to Sonarr" (shows) for a title the library doesn't have.
 * Only appears when that app is connected in Settings and the connection works.
 */
export function AddToArrButton(props: AddToArrButtonProps) {
	const available = useArrAvailable(arrForKind(props.title.kind));
	if (!available) return null;
	return <AddButton {...props} />;
}
