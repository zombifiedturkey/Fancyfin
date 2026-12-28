/** A flat block of colour behind the hero and login screen. */
export function Aurora({ className = "" }: { className?: string }) {
	return (
		<div
			aria-hidden
			className={`absolute inset-0 -z-10 bg-canvas-raised ${className}`}
		/>
	);
}
