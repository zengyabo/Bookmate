---
name: Stitch Design System
colors:
  surface: '#fff8f4'
  surface-dim: '#e0d9d3'
  surface-bright: '#fff8f4'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#faf2ec'
  surface-container: '#f5ece6'
  surface-container-high: '#efe7e1'
  surface-container-highest: '#e9e1db'
  on-surface: '#1e1b18'
  on-surface-variant: '#4e453b'
  inverse-surface: '#34302c'
  inverse-on-surface: '#f8efe9'
  outline: '#80756a'
  outline-variant: '#d2c4b7'
  surface-tint: '#775932'
  primary: '#775932'
  on-primary: '#ffffff'
  primary-container: '#ffd6a5'
  on-primary-container: '#795b34'
  inverse-primary: '#e7c090'
  secondary: '#455f87'
  on-secondary: '#ffffff'
  secondary-container: '#b5d0fd'
  on-secondary-container: '#3e5980'
  tertiary: '#ae2f34'
  on-tertiary: '#ffffff'
  tertiary-container: '#ffd2d0'
  on-tertiary-container: '#b13236'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#ffddb6'
  primary-fixed-dim: '#e7c090'
  on-primary-fixed: '#2a1800'
  on-primary-fixed-variant: '#5c421d'
  secondary-fixed: '#d5e3ff'
  secondary-fixed-dim: '#adc8f5'
  on-secondary-fixed: '#001c3b'
  on-secondary-fixed-variant: '#2d486d'
  tertiary-fixed: '#ffdad8'
  tertiary-fixed-dim: '#ffb3b0'
  on-tertiary-fixed: '#410006'
  on-tertiary-fixed-variant: '#8c1520'
  background: '#fff8f4'
  on-background: '#1e1b18'
  surface-variant: '#e9e1db'
typography:
  h1:
    fontFamily: notoSerif
    fontSize: 32px
    fontWeight: '700'
    lineHeight: '1.2'
  h2:
    fontFamily: notoSerif
    fontSize: 24px
    fontWeight: '600'
    lineHeight: '1.3'
  h3:
    fontFamily: notoSerif
    fontSize: 20px
    fontWeight: '600'
    lineHeight: '1.4'
  body-lg:
    fontFamily: inter
    fontSize: 18px
    fontWeight: '400'
    lineHeight: '1.6'
  body-md:
    fontFamily: inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: '1.5'
  label-md:
    fontFamily: inter
    fontSize: 14px
    fontWeight: '500'
    lineHeight: '1.2'
    letterSpacing: 0.02em
  caption:
    fontFamily: inter
    fontSize: 12px
    fontWeight: '400'
    lineHeight: '1.2'
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  unit: 4px
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 32px
  margin-mobile: 20px
  gutter: 16px
---

## Brand & Style

This design system embodies "Morning Glow & Academic Elegance," a philosophy that bridges the gap between traditional literary culture and cutting-edge artificial intelligence. The brand personality is intellectual yet warm, fostering a sanctuary for deep focus and social discovery. 

The aesthetic is a hybrid of **Minimalism** and **Glassmorphism**. It utilizes expansive whitespace to provide a "breathing" layout that reduces cognitive load during long reading sessions. Translucent layers and soft gradients introduce a modern, tech-forward dimension, while the disciplined use of serif typography maintains a scholarly authority. The emotional goal is to evoke the calm clarity of reading by a window at sunrise.

## Colors

The color palette is anchored in high-readability neutrals and warm, optimistic highlights. 

- **Primary Canvas**: The background uses a light cream (#FFFDF5) to mimic premium book paper, reducing eye strain compared to pure white.
- **Primary Brand**: A warm sunrise gradient (#FFD6A5 to #FFC3A0) is used for high-level brand moments and decorative UI elements.
- **Typography & Structure**: Deep Navy (#1E3A5F) serves as the primary ink, providing sharp contrast for text and structural borders.
- **Accents**: Coral Orange (#FF6B6B) is reserved for call-to-actions, active states, and critical notifications to ensure high visibility.
- **AI Signature**: AI-driven features utilize a soft peach glow effect to distinguish machine-assisted interactions from static content.

## Typography

This design system employs a dual-typeface strategy to balance editorial elegance with functional clarity. 

- **Headlines**: Noto Serif is used for all headings. Its classic proportions evoke the feeling of a printed manuscript, grounding the digital experience in tradition.
- **Body & Interface**: Inter is the workhorse for all body text, navigation elements, and metadata. Its high x-height and neutral character ensure legibility even at small scales on mobile screens. 
- **Reading Experience**: Body text within book views should maintain a generous line height (1.6) and comfortable paragraph spacing to facilitate immersive reading.

## Layout & Spacing

This design system utilizes a **fluid grid** based on an 8px rhythmic scale, with 4px increments for fine-tuned micro-spacing. 

- **Safe Zones**: Mobile layouts adhere to a 20px horizontal margin to prevent content from crowding the edges of the device.
- **Visual Rhythm**: Components like cards and list items are separated by "lg" (24px) spacing to maintain the "breathing" layout principle.
- **Verticality**: Information density should remain low to medium, favoring vertical scrolling and clear section breaks over cluttered screens.

## Elevation & Depth

Depth is established through a combination of **Glassmorphism** and **Ambient Shadows**.

- **Surface Layers**: Primary cards sit on a "Low" elevation, using a subtle 10% opacity Deep Navy shadow with a 12px blur.
- **Glass Effects**: Overlays, such as the AI Assistant panel or floating navigation bars, use a backdrop blur (20px) and a semi-transparent cream fill (#FFFDF5CC). A 1px subtle white inner stroke simulates the edge of glass.
- **AI Glow**: Elements powered by AI utilize a dual-layered shadow—one soft neutral shadow for depth and one outer glow in a pale coral/peach tint to signify "active intelligence."

## Shapes

The shape language is organic and approachable. 
- **Base Components**: Standard buttons and input fields use a 0.5rem (8px) corner radius.
- **Containers**: Content cards and book covers utilize "rounded-lg" (16px) to feel soft and tactile.
- **Special Elements**: Search bars and the "AI Glow" triggers utilize "rounded-xl" (24px) or full pill shapes to distinguish them from static content.
- **Icons**: Icons are linear with rounded terminals (Round/Soft stroke ends) to match the UI's curvature.

## Components

- **Buttons**: Primary buttons feature the Sunrise Gradient with white or navy text. Secondary buttons are outlined in Deep Navy.
- **Cards**: Cards use a white fill with a subtle 1px border (#E5E1D5) and a soft ambient shadow. Glassmorphic cards are used for temporary modal states.
- **AI Assistant**: Represented by a floating action button (FAB) with a persistent "Morning Glow" pulse effect. The interface uses a shimmering skeleton screen during AI processing.
- **Bottom Tab Bar**: A fixed glassmorphic bar. Active icons scale by 1.1x and transition to Coral Orange (#FF6B6B), while inactive icons remain Deep Navy with 60% opacity.
- **Chips**: Used for book genres or tags. Soft peach backgrounds with Deep Navy text, using a full pill radius.
- **Micro-interactions**: Linear icons should subtly "bounce" or scale up when tapped. Page transitions should use a soft horizontal slide or a gentle fade-in to maintain the serene atmosphere.