import { ShieldCheck } from 'lucide-react';
import {cn} from "../../../shared/lib/cn.ts";

interface BrandMarkProps {
    className?: string;
}

export default function BrandMark({ className }: BrandMarkProps) {
    return (
        <span className={cn('inline-flex items-center gap-2.5', className)}>
      <span className="flex h-9 w-9 items-center justify-center rounded-xl bg-accent text-accent-fg">
        <ShieldCheck size={19} strokeWidth={2.2} aria-hidden="true" />
      </span>
      <span className="font-display text-lg font-bold tracking-tight text-foreground">
        winkk
      </span>
    </span>
    );
}