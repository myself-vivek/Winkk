import { useState } from 'react';
import { motion } from 'motion/react';
import { CheckCheck, Eye, EyeOff, Lock } from 'lucide-react';
import { cn } from '../../../shared/lib/cn.ts';

const SAMPLE_MESSAGES = [
    {
        id: '1',
        outgoing: false,
        time: '10:42 AM',
        plain: 'Did the keys rotate cleanly on your laptop?',
        cipher: '9fA3kP...xQ7mL2==',
    },
    {
        id: '2',
        outgoing: true,
        time: '10:43 AM',
        plain: 'Yep — AES-GCM session verified locally.',
        cipher: 'vR8tN1...bW4cZ9==',
    },
    {
        id: '3',
        outgoing: false,
        time: '10:43 AM',
        plain: 'Server only ever saw ciphertext.',
        cipher: 'kD2hJ6...pM5yT0==',
    },
] as const;

export default function EncryptedPreview() {
    const [serverView, setServerView] = useState(false);

    return (
        <motion.div
            initial={{ opacity: 0, y: 18 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45, delay: 0.12 }}
            className="w-full max-w-md overflow-hidden rounded-2xl border border-line bg-elevated shadow-xl"
        >
            <div className="flex items-center justify-between border-b border-line bg-sidebar px-4 py-3">
                <div className="flex items-center gap-2.5">
                    <span className="h-2.5 w-2.5 rounded-full bg-success" aria-hidden="true" />
                    <div>
                        <p className="text-sm font-semibold text-foreground">
                            {serverView ? 'Server Relay View' : 'Aarav'}
                        </p>
                        <p className="flex items-center gap-1 text-[11px] text-muted">
                            <Lock size={11} aria-hidden="true" />
                            {serverView ? 'Zero-knowledge ciphertext' : 'End-to-end encrypted'}
                        </p>
                    </div>
                </div>

                <button
                    type="button"
                    onClick={() => setServerView((prev) => !prev)}
                    className="inline-flex items-center gap-1.5 rounded-lg border border-line bg-canvas px-2.5 py-1.5 text-xs font-medium text-foreground transition-colors hover:bg-badge hover:text-badge-fg"
                >
                    {serverView ? (
                        <>
                            <Eye size={13} aria-hidden="true" /> Device view
                        </>
                    ) : (
                        <>
                            <EyeOff size={13} aria-hidden="true" /> Server view
                        </>
                    )}
                </button>
            </div>

            <div className="flex flex-col gap-3 bg-canvas p-4">
                {SAMPLE_MESSAGES.map((msg) => (
                    <div
                        key={msg.id}
                        className={cn(
                            'max-w-[85%] rounded-2xl px-3.5 py-2.5 text-sm transition-colors',
                            msg.outgoing
                                ? 'self-end rounded-tr-sm bg-bubble-out text-bubble-out-fg'
                                : 'self-start rounded-tl-sm border border-line bg-bubble-in text-bubble-in-fg',
                        )}
                    >
                        <p className={cn(serverView && 'font-mono text-xs tracking-wide opacity-90')}>
                            {serverView ? msg.cipher : msg.plain}
                        </p>
                        <div
                            className={cn(
                                'mt-1 flex items-center justify-end gap-1 text-[11px]',
                                msg.outgoing ? 'text-bubble-out-muted' : 'text-muted',
                            )}
                        >
                            <span>{msg.time}</span>
                            {msg.outgoing && <CheckCheck size={13} aria-hidden="true" />}
                        </div>
                    </div>
                ))}
            </div>

            <div className="flex items-center justify-between border-t border-line bg-sidebar/60 px-4 py-2 text-[11px] text-muted">
                <span className="font-mono">Web Crypto · AES-GCM-256</span>
                <span className="rounded-full bg-badge px-2 py-0.5 font-semibold text-badge-fg">
          {serverView ? 'Opaque' : 'Decrypted'}
        </span>
            </div>
        </motion.div>
    );
}