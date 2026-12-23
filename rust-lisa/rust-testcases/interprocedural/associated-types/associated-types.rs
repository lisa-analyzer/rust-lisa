// associated types of traits and of impl blocks, that are not modeled: a path
// to an associated type denotes any type, even when its name is the one of a
// type of the crate (Point)

use std::process;

struct Point {
    x: i32,
}

trait Shape {
    type Point;
    type Label: Clone;

    fn corner(&self) -> Self::Point;

    fn sides(&self) -> i32 {
        4
    }
}

struct Sq {
    s: i32,
}

struct Rect {
    w: i32,
    h: i32,
}

impl Shape for Sq {
    type Point = i32;
    type Label = i32;

    fn corner(&self) -> Self::Point {
        self.s
    }
}

impl Shape for Rect {
    type Point = (i32, i32);
    type Label = i32;

    fn corner(&self) -> Self::Point {
        (self.w, self.h)
    }
}

fn first<T: Shape>(t: &T) -> T::Point {
    t.corner()
}

fn second<T: Shape>(t: &T) -> <T as Shape>::Point {
    t.corner()
}

fn main() {
    let q = Sq { s: 3 };
    let a = q.corner(); // 3
    let b = first(&q); // 3
    let c = second(&q); // 3
    let d = q.sides(); // 4

    let r = Rect { w: 2, h: 5 };
    let (e, f) = second(&r); // 2 and 5

    // a value that is one of two shapes
    let k = process::id() as i32;
    let mut g = 1;
    if k > 0 {
        g = Sq { s: 7 }.corner();
    }
    let h = g; // 1 or 7

    let p = Point { x: 6 };
    let i = p.x; // 6
}
