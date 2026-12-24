import type { LucideIcon } from 'lucide-react';
import {
    Database,
    EyeOff,
    Fingerprint,
    KeyRound,
    Lock,
    ShieldCheck,
    Timer,
    Users,
    UserX,
    Wifi,
    Zap,
} from 'lucide-react';

export interface HomeItem {
    icon: LucideIcon;
    title: string;
    body: string;
}

export interface NavLinkItem {
    name: string;
    href: string;
    dropdown?: { name: string; href: string }[];
}

export const NAV_LINKS: NavLinkItem[] = [
    { name: 'Features', href: '#features' },
    { name: 'Security', href: '#security' },
    {
        name: 'About us',
        href: '#about-us',
        dropdown: [
            { name: 'Credits', href: '#credits' },
            { name: 'Contact us / Report', href: '#contact-us' },
        ],
    },
];

export const FEATURES: HomeItem[] = [
    {
        icon: Lock,
        title: 'End-to-end encrypted',
        body: 'Every conversation is locked with keys only your devices hold — not even winkk can read them.',
    },
    {
        icon: Zap,
        title: 'Instant everywhere',
        body: 'Messages land in real time across phone, desktop, and web, always in sync.',
    },
    {
        icon: Users,
        title: 'Group channels',
        body: 'Bring a crew together in channels built for real conversation, not noise.',
    },
];

export const SECURITY: HomeItem[] = [
    {
        icon: ShieldCheck,
        title: 'End-to-end encryption',
        body: "Messages are encrypted on the sender's device and decrypted only on the recipient's device.",
    },
    {
        icon: EyeOff,
        title: 'Zero-knowledge server',
        body: 'The server handles encrypted data and never has access to plaintext messages or private encryption keys.',
    },
    {
        icon: Fingerprint,
        title: 'Secure authentication',
        body: 'Session-based device tracking pairs short-lived access tokens with secure refresh-token management.',
    },
    {
        icon: KeyRound,
        title: 'Secure key management',
        body: "Private encryption keys stay on the user's device — only the public key needed to reach you is shared with the server.",
    },
    {
        icon: Database,
        title: 'Encrypted storage',
        body: "Messages held for a recipient who is offline remain encrypted for the entire time they're waiting.",
    },
    {
        icon: Wifi,
        title: 'Secure WebSocket communication',
        body: 'Real-time messages travel over authenticated, encrypted WebSocket connections.',
    },
    {
        icon: UserX,
        title: 'Minimal user data',
        body: 'Signing up is designed to avoid requiring a phone number or an email address.',
    },
    {
        icon: Timer,
        title: 'Temporary data protection',
        body: 'Redis holds only short-lived WebSocket state and handshake data, with automatic expiration where appropriate.',
    },
];

export const CONTACT = {
    email: 'mailto:hello@e2ee.example',
    reportUrl:
        'https://docs.google.com/forms/d/e/1FAIpQLScwLv87RbjTl6-zsoK7Rijp4abEjoEjYOcD0I_rIunUTLK0LQ/viewform',
} as const;

export function scrollToSection(href: string) {
    const id = href.replace(/^#/, '');
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
}