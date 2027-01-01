import { useRef, useState } from 'react';
import { MotionConfig } from 'motion/react';
import { useNavigate } from 'react-router';
import Footer from './components/Footer';
import {
    AboutSection,
    FeaturesSection,
    Hero,
    SecuritySection,
    VisionBand,
} from './components/HomeSections';
import Navbar from './components/Navbar';

export default function HomePage() {
    const navigate = useNavigate();
    const scrollRef = useRef<HTMLDivElement>(null);
    const [scrolled, setScrolled] = useState(false);

    const handleScroll = () => {
        const top = scrollRef.current?.scrollTop ?? 0;
        const next = top > 20;
        setScrolled((prev) => (prev === next ? prev : next));
    };

    const scrollToTop = () => {
        scrollRef.current?.scrollTo({ top: 0, behavior: 'smooth' });
    };

    const handleSignup = () => navigate('/signup/username');
    const handleLogin = () => navigate('/login');

    return (
        <MotionConfig reducedMotion="user">
            <div
                ref={scrollRef}
                onScroll={handleScroll}
                className="h-full overflow-y-auto scroll-smooth bg-canvas text-foreground"
            >
                <Navbar
                    scrolled={scrolled}
                    onTop={scrollToTop}
                    onLogin={handleLogin}
                    onSignup={handleSignup}
                />
                <main>
                    <Hero onSignup={handleSignup} onLogin={handleLogin} />
                    <VisionBand />
                    <FeaturesSection />
                    <SecuritySection />
                    <AboutSection />
                </main>
                <Footer />
            </div>
        </MotionConfig>
    );
}