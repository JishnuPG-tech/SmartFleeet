// Universal Framer Runtime Shim for Next.js / Vite React
import * as React from "react";
export { motion, animate, useMotionValue, useSpring, useTransform, useReducedMotion, useAnimation, AnimatePresence, LayoutGroup } from "framer-motion";

export const addFonts = () => {};
export const addPropertyControls = () => {};
export const ComponentViewportProvider = ({ children }: { children: React.ReactNode }) => children;
export const ControlType = {
    Boolean: 'boolean', Number: 'number', String: 'string',
    Color: 'color', Enum: 'enum', Object: 'object',
    Array: 'array', Image: 'image', ResponsiveImage: 'responsiveImage',
    Font: 'font', Transition: 'transition', Link: 'link',
    Padding: 'padding', BorderRadius: 'borderRadius', Gap: 'gap', Border: 'border',
    SegmentedControl: 'segmentedControl'
};
export const cx = (...args: any[]) => args.filter(Boolean).join(" ");
export const getFonts = () => [];
export const getFontsFromSharedStyle = () => [];
export const getPropertyControls = () => ({});
export const Link = React.forwardRef<HTMLAnchorElement, React.AnchorHTMLAttributes<HTMLAnchorElement>>(({ href, children, ...props }, ref) => 
    React.createElement("a", { ref, href: href || "#", ...props }, children)
);
export const Image = React.forwardRef<HTMLImageElement, React.ImgHTMLAttributes<HTMLImageElement> & { src?: any }>(({ src, alt, style, className, ...props }, ref) => {
    let imageSrc = src;
    let srcSet: string | undefined = undefined;
    if (src && typeof src === "object") {
        imageSrc = src.src || src.url || src.srcSet || "";
        srcSet = src.srcSet;
    }
    return React.createElement("img", {
        ref,
        src: imageSrc,
        srcSet,
        alt: alt || "",
        className,
        style: { maxWidth: "100%", height: "auto", display: "block", ...style },
        ...props
    });
});
export const RichText = ({ text, children, style, ...props }: any) => React.createElement("div", { style: { ...style }, ...props }, children || text);
export const SmartComponentScopedContainer = ({ children, ...props }: any) => React.createElement("div", props, children);
export const useComponentViewport = () => ({ width: 1200, height: 800 });
export const useLocaleInfo = () => ({ locale: "en-US" });
export const useLocaleCode = () => "en-US";
export const useActiveVariantCallback = (baseVariant: any, callback: any) => ({ activeVariantCallback: callback || (() => {}) });
export const useVariantState = ({ defaultVariant = "default", variant }: any = {}) => {
    const active = variant || defaultVariant;
    const [currentVariant, setVariant] = React.useState(active);
    return { baseVariant: active, currentVariant, setVariant, clearFinishedVariantCallback: () => {}, classNames: "", variants: [currentVariant] };
};
export const withCSS = (Component: any) => Component;
export const withFX = (Component: any) => Component;
export const withOptimizedAppearEffect = (Component: any) => Component;
export const useIsStaticRenderer = () => false;
export const RenderTarget = { current: () => "canvas", hasRestrictions: () => false };
export const Frame = React.forwardRef(({ children, ...props }: any, ref) => React.createElement("div", { ref, ...props }, children));
export const Stack = React.forwardRef(({ children, ...props }: any, ref) => React.createElement("div", { ref, ...props }, children));
