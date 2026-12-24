import { scrollToSection } from '../homeContent';
import BrandMark from './BrandMark';

const FOOTER_LINKS = [
    { name: 'Features', href: '#features' },
    { name: 'Security', href: '#security' },
    { name: 'About', href: '#about-us' },
] as const;

export default function Footer() {
    return (
        <footer className="border-t border-line bg-sidebar">
            <div className="mx-auto max-w-6xl px-6 py-10">
                <div className="flex flex-col gap-6 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                        <BrandMark />
                        <p className="mt-3 max-w-xs text-sm text-muted">
                            Private messaging, built for real conversation.
                        </p>
                    </div>

                    <ul className="flex flex-wrap items-center gap-6">
                        {FOOTER_LINKS.map((link) => (
                            <li key={link.name}>
                                <a
                                    href={link.href}
                                    onClick={(e) => {
                                        e.preventDefault();
                                        scrollToSection(link.href);
                                    }}
                                    className="text-sm text-muted transition-colors hover:text-foreground"
                                >
                                    {link.name}
                                </a>
                            </li>
                        ))}
                    </ul>
                </div>

                <div className="mt-8 border-t border-line pt-5 text-xs text-muted">
                    © 2026 winkk. All rights reserved.
                </div>
            </div>
        </footer>
    );
}