import { useState, useRef, useEffect } from "react";
import type { WorkImage } from "../types";
import Lightbox from "./Lightbox";

// object-contain can leave horizontal space inside the image element.
function alignCaption(image: HTMLImageElement | null) {
  if (!image || typeof ResizeObserver === "undefined") return;

  const update = () => {
    if (!image.naturalHeight) return;
    const { width, height } = image.getBoundingClientRect();
    const visibleWidth = Math.min(width, height * (image.naturalWidth / image.naturalHeight));
    image.parentElement?.style.setProperty("--caption-inset", `${(width - visibleWidth) / 2}px`);
  };
  let frame = 0;
  const observer = new ResizeObserver(() => {
    cancelAnimationFrame(frame);
    frame = requestAnimationFrame(update);
  });
  observer.observe(image);
  image.addEventListener("load", update);
  return () => {
    cancelAnimationFrame(frame);
    observer.disconnect();
    image.removeEventListener("load", update);
  };
}

function Caption({ title, year, medium, dimensions }: WorkImage) {
  if (!title && !year && !medium && !dimensions) return null;

  return (
    <div className="mt-1 flex w-full pl-[var(--caption-inset,0px)] shrink-0 flex-col self-center text-left font-mono text-xs text-[#8a8a80] wrap-anywhere">
      {title && (
        <strong className="text-sm leading-[1.125rem] mb-1 last:mb-0 font-bold text-[#1a1a1a]">
          {title}
        </strong>
      )}
      {year != null && <span>{year}</span>}
      {medium && <span>{medium}</span>}
      {dimensions && <span>{dimensions}</span>}
    </div>
  );
}

interface Props {
  images: WorkImage[];
}

// Horizontal swipe recognition: locks to an axis after a few pixels of
// movement, tracks the drag offset for the live transform, and calls
// onNext/onPrev when the release passes a distance or velocity threshold.
function useSwipeNavigation({
  containerRef,
  onNext,
  onPrev,
}: {
  containerRef: React.RefObject<HTMLDivElement | null>;
  onNext: () => void;
  onPrev: () => void;
}) {
  const touchStartX = useRef(0);
  const touchStartY = useRef(0);
  const touchStartTime = useRef(0);
  const touchCurrentX = useRef(0);
  const isHorizontal = useRef<boolean | null>(null);
  const [dragOffset, setDragOffset] = useState(0);
  const [isDragging, setIsDragging] = useState(false);

  const onTouchStart = (e: React.TouchEvent) => {
    touchStartX.current = e.targetTouches[0].clientX;
    touchStartY.current = e.targetTouches[0].clientY;
    touchStartTime.current = Date.now();
    isHorizontal.current = null;
    setIsDragging(true);
    setDragOffset(0);
  };

  const onTouchMove = (e: React.TouchEvent) => {
    const dx = e.targetTouches[0].clientX - touchStartX.current;
    const dy = e.targetTouches[0].clientY - touchStartY.current;

    if (isHorizontal.current === null && Math.hypot(dx, dy) > 4) {
      isHorizontal.current = Math.abs(dx) > Math.abs(dy);
    }

    if (!isHorizontal.current) {
      return;
    }

    touchCurrentX.current = e.targetTouches[0].clientX;
    setDragOffset(dx);
  };

  const onTouchEnd = () => {
    if (!isHorizontal.current) {
      setIsDragging(false);
      setDragOffset(0);
      return;
    }

    const dx = touchCurrentX.current - touchStartX.current;
    const containerWidth = containerRef.current?.offsetWidth ?? window.innerWidth;
    const elapsed = Math.max(Date.now() - touchStartTime.current, 1);
    const velocity = dx / elapsed;

    if (dx < -(containerWidth * 0.3) || velocity < -0.4) {
      onNext();
    } else if (dx > containerWidth * 0.3 || velocity > 0.4) {
      onPrev();
    }

    setIsDragging(false);
    setDragOffset(0);
  };

  return { dragOffset, isDragging, touchHandlers: { onTouchStart, onTouchMove, onTouchEnd } };
}

export default function WorkSlider({ images }: Props) {
  const total = images.length;
  // [clone of last, ...real slides, clone of first]
  const slides = [images[total - 1], ...images, images[0]];

  const [lightbox, setLightbox] = useState<WorkImage | null>(null);
  const [index, setIndex] = useState(1); // 1 = first real slide
  const indexRef = useRef(1); // always current — avoids stale closure in onTransitionEnd
  const [transitionEnabled, setTransitionEnabled] = useState(true);

  const containerRef = useRef<HTMLDivElement>(null);

  const realIndex = (((index - 1) % total) + total) % total;

  useEffect(() => {
    gtag("event", "slide_viewed", {
      slide_position: realIndex + 1,
      slide_title: images[realIndex].title,
    });
  }, [realIndex, images]);

  const prev = () => {
    setTransitionEnabled(true);
    setIndex((i) => {
      const next = Math.max(i - 1, 0);
      indexRef.current = next;
      return next;
    });
    gtag("event", "slider_prev");
  };

  const next = () => {
    setTransitionEnabled(true);
    setIndex((i) => {
      const next = Math.min(i + 1, total + 1);
      indexRef.current = next;
      return next;
    });
    gtag("event", "slider_next");
  };

  const onTransitionEnd = () => {
    const i = indexRef.current;
    if (i === 0) {
      // Landed on clone of last — snap to real last without animation
      setTransitionEnabled(false);
      indexRef.current = total;
      setIndex(total);
    } else if (i === total + 1) {
      // Landed on clone of first — snap to real first without animation
      setTransitionEnabled(false);
      indexRef.current = 1;
      setIndex(1);
    }
  };

  const { dragOffset, isDragging, touchHandlers } = useSwipeNavigation({
    containerRef,
    onNext: next,
    onPrev: prev,
  });

  // Re-enable transition one frame after the silent snap renders
  useEffect(() => {
    if (!transitionEnabled) {
      const id = requestAnimationFrame(() => setTransitionEnabled(true));
      return () => cancelAnimationFrame(id);
    }
  }, [transitionEnabled]);

  return (
    <div className="relative flex-1 flex flex-col items-center justify-start min-h-0 select-none overflow-hidden">
      {/* Track */}
      <div ref={containerRef} className="relative w-full flex-1 min-h-0">
        <div className="w-full h-full overflow-hidden touch-pan-y" {...touchHandlers}>
          <div
            className="flex h-full"
            style={{
              transform: `translateX(calc(-${index * 100}% + ${dragOffset}px))`,
              transition:
                isDragging || !transitionEnabled
                  ? "none"
                  : "transform 350ms cubic-bezier(0.25, 1, 0.5, 1)",
            }}
            onTransitionEnd={onTransitionEnd}
          >
            {slides.map((slide, i) => (
              <div
                key={i}
                className="w-full h-full flex-shrink-0 flex items-center justify-center px-6 md:px-0"
              >
                <div
                  className="h-full max-w-full flex flex-col justify-center"
                  style={{ width: "fit-content" }}
                >
                  <img
                    ref={alignCaption}
                    src={slide.url}
                    alt={slide.title}
                    className="min-h-0 object-contain object-bottom cursor-zoom-in"
                    style={{
                      height: "auto",
                      maxHeight: "100%",
                      width: "auto",
                    }}
                    draggable={false}
                    onClick={() => {
                      if (Math.abs(dragOffset) < 5) {
                        setLightbox(slide);
                        gtag("event", "lightbox_opened", {
                          slide_position: realIndex + 1,
                          slide_title: slide.title,
                        });
                      }
                    }}
                  />
                  <Caption {...slide} />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>
      <nav
        aria-label="Gallery"
        className="sticky bottom-0 flex min-h-12 w-full shrink-0 items-center justify-center gap-3 border-t border-gray-200 bg-white pb-[env(safe-area-inset-bottom)] md:static md:contents"
      >
        {total > 1 && (
          <button
            onClick={prev}
            aria-label="Previous"
            className="flex md:absolute left-6 md:top-1/2 md:-translate-y-1/2 size-12 md:size-10 items-center justify-center text-black hover:opacity-50 transition-opacity"
          >
            <svg
              width="24"
              height="24"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.5"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <polyline points="15 18 9 12 15 6" />
            </svg>
          </button>
        )}
        <div
          className="md:hidden font-mono text-gray-500"
          style={{ fontSize: "12px" }}
          aria-live="polite"
          aria-label={`Image ${realIndex + 1} of ${total}`}
        >
          {String(realIndex + 1).padStart(String(total).length, "0")} / {total}
        </div>
        {total > 1 && (
          <button
            onClick={next}
            aria-label="Next"
            className="flex md:absolute right-6 md:top-1/2 md:-translate-y-1/2 size-12 md:size-10 items-center justify-center text-black hover:opacity-50 transition-opacity"
          >
            <svg
              width="24"
              height="24"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.5"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <polyline points="9 18 15 12 9 6" />
            </svg>
          </button>
        )}
      </nav>

      {lightbox && <Lightbox image={lightbox} onClose={() => setLightbox(null)} />}

      {/* Dot indicators */}
      {/* <div className="flex justify-center gap-3 mt-5">
        {images.map((_, i) => (
          <button
            key={i}
            onClick={() => {
              setTransitionEnabled(true);
              indexRef.current = i + 1;
              setIndex(i + 1);
            }}
            aria-label={`Go to slide ${i + 1}`}
            aria-current={i === realIndex ? "true" : undefined}
            className={`w-2 h-2 rounded-full transition-colors ${i === realIndex ? "bg-black" : "bg-black/30"}`}
          />
        ))}
      </div> */}
    </div>
  );
}
