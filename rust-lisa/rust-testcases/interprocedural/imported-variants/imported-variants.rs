// variants of enums imported by use declarations, as values and as patterns

use Color::Blue as B;
use Color::*;
use Message::*;
use Shape::{Circle, Rect};
use std::cmp::max;

fn code(c: Color) -> i32 {
    let mut r = 0;
    match c {
        Red => r = 1,
        Green => r = 2,
        B => r = 3,
    }
    r
}

fn area(s: Shape) -> i32 {
    let mut r = 0;
    match s {
        Circle(k) => r = k * 3,
        Rect(w, h) => r = w * h,
    }
    r
}

fn length(m: Message) -> i32 {
    let mut r = 0;
    match m {
        Quit => r = 0,
        Move { x, y } => r = x + y,
    }
    r
}

fn pick(k: i32) -> i32 {
    let mut c = Red;
    if k > 0 {
        c = Blue;
    }
    // Red or Blue
    let mut r = 0;
    match c {
        Red => r = 1,
        Green => r = 2,
        B => r = 3,
    }
    r
}

// a module importing the variants re-exported by another one
mod paint {
    pub use super::Color::*;
}

mod user {
    use super::paint::*;

    pub fn get() -> i32 {
        super::code(Green)
    }
}

// declared after the code using them
enum Color {
    Red,
    Green,
    Blue,
}

enum Shape {
    Circle(i32),
    Rect(i32, i32),
}

enum Message {
    Quit,
    Move { x: i32, y: i32 },
}

fn main() {
    let a = code(Green); // 2
    let b = code(B); // 3
    let c = area(Rect(2, 5)); // 10
    let d = area(Circle(2)); // 6
    let e = length(Move { x: 1, y: 4 }); // 5
    let f = length(Quit); // 0
    let g = pick(max(1, 2)); // 1 or 3 (0 too: no arm rules out Red or Blue)
    let h = user::get(); // 2
}
