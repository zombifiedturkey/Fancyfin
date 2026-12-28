import { useEffect, useState } from "react";

function now() {
	return new Date().toLocaleTimeString([], {
		hour: "numeric",
		minute: "2-digit",
	});
}

/** The paper block at the right end of the top bar. */
export function Clock({ className = "" }: { className?: string }) {
	const [time, setTime] = useState(now);
	useEffect(() => {
		const timer = window.setInterval(() => setTime(now()), 15_000);
		return () => window.clearInterval(timer);
	}, []);
	return (
		<div
			aria-hidden
			className={`flex items-center justify-center bg-paper px-3 text-2xl font-extrabold text-ink-dark ${className}`}
		>
			{time}
		</div>
	);
}
