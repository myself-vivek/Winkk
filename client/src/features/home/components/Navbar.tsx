import { useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { ChevronDown, Menu, X } from 'lucide-react';
import { cn} from "../../../shared/lib/cn.ts";
import { NAV_LINKS, scrollToSection } from '../homeContent';
import BrandMark from './BrandMark';

interface NavbarProps {
    scrolled: boolean;
    onTop: () => void;
    onLogin: () => void;
    onSignup: () => void;
}

export default function Navbar({ scrolled, onTop, onLogin, onSignup }: NavbarProps) {
    const [open, setOpen] = useState(false);
    const [activeDropdown, setActiveDropdown] = useState<string | null>(null);

    const handleLinkClick = (e: React.MouseEvent<HTMLAnchorElement>, href: string) => {
        e.preventDefault();
        setOpen(false);
        setActiveDropdown(null);
        scrollToSection(href);
    };

    return (
        <header
            className={cn(
                'sticky top-0 z-50 transition-colors duration-200',
                scrolled
                    ? 'border-b border-line bg-sidebar/85 backdrop-blur-md'
                    : 'border-b border-transparent bg-canvas/80 backdrop-blur-xs',
            )}
        >
            <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-6">
                <button
                    type="button"
                    onClick={onTop}
                    aria-label="Scroll to top"
                    className="rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
                >
                    <BrandMark />
                </button>

                <nav className="hidden items-center gap-7 md:flex">
                    {NAV_LINKS.map((item) => (
                        <div
                            key={item.name}
                            className="relative"
                            onMouseEnter={() => item.dropdown && setActiveDropdown(item.name)}
                            onMouseLeave={() => setActiveDropdown(null)}
                        >
                            <a
                                href={item.href}
                                onClick={(e) => handleLinkClick(e, item.href)}
                                className="flex items-center gap-1 py-2 text-sm font-medium text-muted transition-colors hover:text-foreground"
                            >
                                {item.name}
                                {item.dropdown && <ChevronDown size={14} aria-hidden="true" />}
                            </a>

                            <AnimatePresence>
                                {item.dropdown && activeDropdown === item.name && (
                                    <motion.div
                                        initial={{ opacity: 0, y: 6 }}
                                        animate={{ opacity: 1, y: 0 }}
                                        exit={{ opacity: 0, y: 6 }}
                                        transition={{ duration: 0.15 }}
                                        className="absolute left-0 top-full min-w-44 rounded-xl border border-line bg-elevated p-1.5 shadow-lg"
                                    >
                                        {item.dropdown.map((sub) => (
                                            <a
                                                key={sub.name}
                                                href={sub.href}
                                                onClick={(e) => handleLinkClick(e, sub.href)}
                                                className="block rounded-lg px-3 py-2 text-sm text-foreground transition-colors hover:bg-sidebar"
                                            >
                                                {sub.name}
                                            </a>
                                        ))}
                                    </motion.div>
                                )}
                            </AnimatePresence>
                        </div>
                    ))}
                </nav>

                <div className="hidden items-center gap-2.5 md:flex">
                    <button
                        type="button"
                        onClick={onLogin}
                        className="rounded-lg border border-line px-4 py-2 text-sm font-medium text-foreground transition-colors hover:bg-sidebar"
                    >
                        Log in
                    </button>
                    <button
                        type="button"
                        onClick={onSignup}
                        className="rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-accent-fg transition-colors hover:bg-accent-hover"
                    >
                        Sign up
                    </button>
                </div>

                <button
                    type="button"
                    aria-label="Toggle menu"
                    onClick={() => setOpen((prev) => !prev)}
                    className="rounded-lg p-2 text-foreground hover:bg-sidebar md:hidden"
                >
                    {open ? <X size={20} aria-hidden="true" /> : <Menu size={20} aria-hidden="true" />}
                </button>
            </div>

            <AnimatePresence>
                {open && (
                    <motion.div
                        initial={{ opacity: 0, height: 0 }}
                        animate={{ opacity: 1, height: 'auto' }}
                        exit={{ opacity: 0, height: 0 }}
                        transition={{ duration: 0.18 }}
                        className="overflow-hidden border-b border-line bg-sidebar md:hidden"
                    >
                        <div className="flex flex-col gap-3 px-6 py-4">
                            {NAV_LINKS.map((item) => (
                                <div key={item.name} className="flex flex-col gap-1.5">
                                    <a
                                        href={item.href}
                                        onClick={(e) => handleLinkClick(e, item.href)}
                                        className="text-sm font-medium text-foreground"
                                    >
                                        {item.name}
                                    </a>
                                    {item.dropdown && (
                                        <div className="flex flex-col gap-1.5 border-l border-line pl-3">
                                            {item.dropdown.map((sub) => (
                                                <a
                                                    key={sub.name}
                                                    href={sub.href}
                                                    onClick={(e) => handleLinkClick(e, sub.href)}
                                                    className="text-sm text-muted hover:text-foreground"
                                                >
                                                    {sub.name}
                                                </a>
                                            ))}
                                        </div>
                                    )}
                                </div>
                            ))}
                            <div className="mt-2 flex gap-2.5 pt-2 border-t border-line">
                                <button
                                    type="button"
                                    onClick={onLogin}
                                    className="flex-1 rounded-lg border border-line bg-elevated px-4 py-2 text-sm font-medium text-foreground"
                                >
                                    Log in
                                </button>
                                <button
                                    type="button"
                                    onClick={onSignup}
                                    className="flex-1 rounded-lg bg-accent px-4 py-2 text-sm font-semibold text-accent-fg"
                                >
                                    Sign up
                                </button>
                            </div>
                        </div>
                    </motion.div>
                )}
            </AnimatePresence>
        </header>
    );
}