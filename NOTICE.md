# Notices and attribution

## Rules and design reference

CUBEVERSE reproduces the rules of the **Cube** puzzle from Simon Tatham's Portable Puzzle Collection.
The rules were checked against the official manual (chapter 4, "Cube"), which is copyright 2004-2010 Simon Tatham
and may be distributed under the MIT licence. The puzzle collection is at
https://www.chiark.greenend.org.uk/~sgtatham/puzzles/

No source code from the Portable Puzzle Collection is copied into this project. The orientation and colour
exchange logic is implemented independently in Java and is verified by tests (see backend/src/test).

## Third-party software

| Component | Licence |
|---|---|
| React, React DOM | MIT |
| Three.js, React Three Fiber | MIT |
| Vite, Vitest, TypeScript | MIT / Apache-2.0 |
| JUnit Platform Console Standalone 1.9.1 (backend/lib) | EPL-2.0 |

The backend uses only the Java standard library (`com.sun.net.httpserver`, `java.util`) and has no other runtime dependency.
