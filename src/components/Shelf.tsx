import {
	type ReactNode,
	useCallback,
	useEffect,
	useRef,
	useState,
} from "react";
import { rowTitle } from "./blocks";

type ShelfProps = {
	title: string;
	/** Something to show at the right of the heading, such as a "See all" link. */
	action?: ReactNode;
	/** Extra controls under the heading, such as season tabs. */
	toolbar?: ReactNode;
	/** The row's items: <li> elements. */
	children: ReactNode;
};

function Chevron({ direction }: { direction: "left" | "right" }) {
	return (
		<svg
			aria-hidden
			viewBox="0 0 24 24"
			className="size-5"
			fill="none"
			stroke="currentColor"
			strokeWidth="2.5"
			strokeLinecap="round"
			strokeLinejoin="round"
		>
			<path d={direction === "left" ? "M15 5l-7 7 7 7" : "M9 5l7 7-7 7"} />
		</svg>
	);
}

const arrowButton =
	"pointer-events-auto flex h-14 w-10 cursor-pointer items-center justify-center bg-charcoal text-ink transition-colors hover:bg-tomato hover:text-ember";

/** A titled horizontal row. A charcoal title block, then tiles with 4px gaps that scroll off the right edge. */
export function Shelf({ title, action, toolbar, children }: ShelfProps) {
	const scroller = useRef<HTMLDivElement>(null);
	const [edges, setEdges] = useState({ left: false, right: false });

	// Work out whether there is more to scroll to on either side.
	const updateEdges = useCallback(() => {
		const element = scroller.current;
		if (!element) return;
		const left = element.scrollLeft > 4;
		const right =
			element.scrollLeft + element.clientWidth < element.scrollWidth - 4;
		setEdges((prev) =>
			prev.left === left && prev.right === right ? prev : { left, right },
		);
	}, []);

	useEffect(() => {
		const element = scroller.current;
		if (!element) return;
		updateEdges();
		const observer = new ResizeObserver(updateEdges);
		observer.observe(element);
		if (element.firstElementChild) observer.observe(element.firstElementChild);
		return () => observer.disconnect();
	}, [updateEdges]);

	const scrollByPage = (direction: -1 | 1) => {
		const element = scroller.current;
		if (!element) return;
		const reduceMotion = window.matchMedia(
			"(prefers-reduced-motion: reduce)",
		).matches;
		element.scrollBy({
			left: direction * element.clientWidth * 0.85,
			behavior: reduceMotion ? "auto" : "smooth",
		});
	};

	return (
		<section aria-label={title} className="mt-1 first:mt-0">
			<div className="flex gap-1 px-1">
				<h2 className={`${rowTitle} min-w-0 flex-1 truncate`}>{title}</h2>
				{action}
			</div>
			{toolbar && <div className="mt-1 px-1">{toolbar}</div>}

			<div className="group/shelf @container relative mt-1">
				<div
					ref={scroller}
					onScroll={updateEdges}
					className="hide-scrollbar -my-1 overflow-x-auto px-1 py-1"
				>
					<ul className="flex w-max gap-1">{children}</ul>
				</div>

				{/* Arrows appear when you hover the row. Touch screens swipe instead. */}
				{edges.left && (
					<div className="pointer-events-none absolute left-1 top-[30%] opacity-0 transition-opacity group-focus-within/shelf:opacity-100 group-hover/shelf:opacity-100 [@media(hover:none)]:hidden">
						<button
							type="button"
							aria-label={`Scroll ${title} left`}
							onClick={() => scrollByPage(-1)}
							className={arrowButton}
						>
							<Chevron direction="left" />
						</button>
					</div>
				)}
				{edges.right && (
					<div className="pointer-events-none absolute right-1 top-[30%] opacity-0 transition-opacity group-focus-within/shelf:opacity-100 group-hover/shelf:opacity-100 [@media(hover:none)]:hidden">
						<button
							type="button"
							aria-label={`Scroll ${title} right`}
							onClick={() => scrollByPage(1)}
							className={arrowButton}
						>
							<Chevron direction="right" />
						</button>
					</div>
				)}
			</div>
		</section>
	);
}
