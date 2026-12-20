import { Sparkles } from 'lucide-react';
import { useEffect, useRef } from 'react';

export const BETA_DESIGN_NOTICE_TITLE = 'ข้อควรทราบเกี่ยวกับฟังก์ชันนี้';

export const BETA_DESIGN_NOTICE_PARAGRAPHS = [
  'ฟังก์ชันนี้เพิ่งผ่านการพัฒนาในระยะเริ่มต้น และยังไม่ได้รับการปรับแต่งประสิทธิภาพอย่างครบถ้วน การทำงานบางส่วนจึงอาจยังไม่เป็นไปตามที่คาดหวัง โดยเฉพาะในด้านการประมวลผล ซึ่งอาจเกิดความล่าช้า การตอบสนองที่ไม่ต่อเนื่อง หรือการหยุดชะงักชั่วคราวได้ ขึ้นอยู่กับสภาพแวดล้อมและข้อจำกัดของอุปกรณ์ที่ใช้งาน',
  'ในส่วนของ UX/UI รูปแบบการจัดวาง องค์ประกอบภาพ และพฤติกรรมของแอนิเมชันยังอาจมีการเปลี่ยนแปลงในภายหลัง เนื่องจากการออกแบบในเวอร์ชันนี้ยังอยู่ระหว่างการประเมินความเหมาะสม จึงไม่อาจรับประกันได้ว่ารูปแบบที่ปรากฏจะตรงกับความต้องการของผู้ใช้ทุกคน',
  'หากคุณพบว่าฟังก์ชันนี้ยังไม่เหมาะกับการใช้งานของคุณ ไม่ว่าจะเป็นด้านประสิทธิภาพ รูปภาพ หรือประสบการณ์โดยรวม คุณสามารถปิดใช้งานได้ทุกเมื่อโดยไม่จำเป็นต้องฝืนใช้งานต่อ การเปิดใช้งานเป็นทางเลือกของคุณ และการปิดใช้งานก็เป็นทางเลือกเช่นเดียวกัน',
  'หากไม่ตอบโจทย์ ก็ปิดไว้ก่อน',
];

/** The caution shown before Beta Design turns on; confirming restarts the app. */
export function BetaDesignNotice({ onConfirm, onDismiss }: { onConfirm: () => void; onDismiss: () => void }) {
  const card = useRef<HTMLDivElement>(null);
  const confirm = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const previous = document.activeElement as HTMLElement | null;
    confirm.current?.focus();
    const onKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        onDismiss();
        return;
      }
      if (event.key !== 'Tab' || !card.current) return;
      const focusable = [...card.current.querySelectorAll<HTMLElement>('button')];
      if (!focusable.length) return;
      const first = focusable[0]!;
      const last = focusable[focusable.length - 1]!;
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    };
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('keydown', onKey);
      previous?.focus();
    };
  }, [onDismiss]);

  return (
    <div
      className="nebula fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 [backdrop-filter:blur(8px)]"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onDismiss();
      }}
    >
      <div
        ref={card}
        role="dialog"
        aria-modal="true"
        aria-labelledby="beta-design-notice-title"
        aria-describedby="beta-design-notice-body"
        className="w-full max-w-[400px] rounded-(--nebula-radius-sm) border border-(--nebula-border) bg-[#14102a] p-5 text-(--nebula-text) shadow-(--nebula-shadow-2) sm:p-6"
      >
        <div className="flex items-center gap-3">
          <span
            className="grid size-11 flex-none place-items-center rounded-full bg-(--nebula-surface-3) text-(--nebula-accent)"
            aria-hidden="true"
          >
            <Sparkles size={22} />
          </span>
          <h2
            id="beta-design-notice-title"
            className="text-[20px] leading-tight font-bold tracking-[-0.01em] text-(--nebula-heading)"
          >
            {BETA_DESIGN_NOTICE_TITLE}
          </h2>
        </div>
        <div
          id="beta-design-notice-body"
          className="mt-4 max-h-[52vh] space-y-2.5 overflow-y-auto pe-1 text-[14px] leading-[1.6] text-[#cfc4f2] [scrollbar-width:thin]"
        >
          {BETA_DESIGN_NOTICE_PARAGRAPHS.map((paragraph, index) => (
            <p key={index}>{paragraph}</p>
          ))}
        </div>
        <div className="mt-5 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <button
            type="button"
            className="min-h-11 rounded-[14px] px-4 text-[15px] font-semibold text-(--nebula-muted) transition-colors duration-150 hover:bg-white/5 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--nebula-accent) active:bg-white/10"
            onClick={onDismiss}
          >
            ยกเลิก
          </button>
          <button
            ref={confirm}
            type="button"
            className="min-h-11 rounded-[14px] bg-(--nebula-accent) px-4 text-[15px] font-bold text-[#140c2e] transition-[transform,background-color] duration-150 hover:brightness-110 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white active:scale-[0.98]"
            onClick={onConfirm}
          >
            ยอมรับและเปิดใช้งาน
          </button>
        </div>
      </div>
    </div>
  );
}
