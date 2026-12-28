import { Link } from "@tanstack/react-router";
import { AnimatePresence, motion } from "motion/react";
import { useEffect, useRef, useState } from "react";
import { useAuth, useSession } from "../auth/AuthProvider";
import { useIsAdmin } from "../lib/admin-queries";
import { barBlock } from "./blocks";

/** Avatar button in the nav with a small menu: who you are, and sign out. */
export function UserMenu({ searchOpen = false }: { searchOpen?: boolean }) {
	const session = useSession();
	const { signOut } = useAuth();
	const isAdmin = useIsAdmin();
	const [open, setOpen] = useState(false);
	const rootRef = useRef<HTMLDivElement>(null);
	const buttonRef = useRef<HTMLButtonElement>(null);

	// Close on outside click or Escape.
	useEffect(() => {
		if (!open) return;

		const onPointerDown = (event: PointerEvent) => {
			if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
		};
		const onKeyDown = (event: KeyboardEvent) => {
			if (event.key === "Escape") {
				setOpen(false);
				buttonRef.current?.focus();
			}
		};

		document.addEventListener("pointerdown", onPointerDown);
		document.addEventListener("keydown", onKeyDown);
		return () => {
			document.removeEventListener("pointerdown", onPointerDown);
			document.removeEventListener("keydown", onKeyDown);
		};
	}, [open]);

	return (
		<div
			ref={rootRef}
			className={`relative h-full flex-1 ${searchOpen ? "hidden lg:block" : ""}`}
		>
			<button
				ref={buttonRef}
				type="button"
				aria-haspopup="menu"
				aria-expanded={open}
				aria-label={`Account menu for ${session.userName}`}
				onClick={() => setOpen((value) => !value)}
				className={`${barBlock} w-full cursor-pointer ${open ? "!bg-ink !text-ember" : ""}`}
			>
				Menu
			</button>

			<AnimatePresence>
				{open && (
					<motion.div
						role="menu"
						initial={{ opacity: 0, x: 24 }}
						animate={{ opacity: 1, x: 0 }}
						exit={{ opacity: 0, x: 24 }}
						transition={{ duration: 0.14, ease: [0.2, 0, 0, 1] }}
						className="absolute right-0 top-full z-50 mt-1 flex w-64 flex-col gap-1 bg-canvas p-1"
					>
						<div className="bg-ocean px-4 py-3">
							<p className="truncate text-2xl font-extrabold text-ink">
								{session.userName}
							</p>
							<p className="text-sm font-bold text-ice">
								Fancyfin v{__APP_VERSION__}
							</p>
						</div>
						{isAdmin.data && (
							<Link
								to="/attention"
								role="menuitem"
								onClick={() => setOpen(false)}
								className="block bg-charcoal px-4 py-2.5 text-left text-xl font-extrabold text-ink hover:bg-glass-strong"
							>
								Attention
							</Link>
						)}
						<button
							type="button"
							role="menuitem"
							onClick={() => {
								setOpen(false);
								void signOut();
							}}
							className="w-full cursor-pointer bg-charcoal px-4 py-2.5 text-left text-xl font-extrabold text-ink hover:bg-glass-strong"
						>
							Sign out
						</button>
					</motion.div>
				)}
			</AnimatePresence>
		</div>
	);
}
