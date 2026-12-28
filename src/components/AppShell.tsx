import { Link, Outlet } from "@tanstack/react-router";
import { useState } from "react";
import { barBlock } from "./blocks";
import { Clock } from "./Clock";
import { PeekHost } from "./PeekPanel";
import { SearchBox } from "./SearchBox";
import { SettingsDialog } from "./SettingsDialog";
import { UserMenu } from "./UserMenu";

const NAV_LINKS = [
	{ label: "Movies", to: "/movies" as const },
	{ label: "TV Shows", to: "/shows" as const },
];

export function AppShell() {
	const [searchOpen, setSearchOpen] = useState(false);
	const [settingsOpen, setSettingsOpen] = useState(false);

	return (
		<div className="relative min-h-dvh bg-canvas">
			<header className="fixed inset-x-0 top-0 z-50 bg-canvas p-1">
				<nav aria-label="Primary" className="flex h-[50px] gap-1">
					<Link
						to="/movies"
						aria-label="Fancyfin"
						className="flex h-full w-32 shrink-0 items-center justify-center bg-tomato text-3xl font-extrabold tracking-tight text-ember sm:w-[150px]"
					>
						FANCYFIN
					</Link>

					{NAV_LINKS.map((item) => (
						<Link
							key={item.label}
							to={item.to}
							className={`${barBlock} flex-1 ${searchOpen ? "hidden lg:flex" : ""}`}
						>
							{item.label}
						</Link>
					))}

					<SearchBox onOpenChange={setSearchOpen} />

					<button
						type="button"
						onClick={() => setSettingsOpen(true)}
						className={`${barBlock} flex-1 cursor-pointer ${searchOpen ? "hidden lg:flex" : "hidden sm:flex"}`}
					>
						Settings
					</button>

					<UserMenu searchOpen={searchOpen} />

					<Clock className="hidden w-[110px] shrink-0 md:flex" />
				</nav>
			</header>

			<main className="pt-[var(--nav-height)]">
				<Outlet />
			</main>

			<PeekHost />
			{settingsOpen && (
				<SettingsDialog onClose={() => setSettingsOpen(false)} />
			)}
		</div>
	);
}
