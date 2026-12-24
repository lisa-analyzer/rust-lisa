// impl blocks for primitive types: their methods are called on the values of
// the types, as the ones of the standard library

use std::ops::Mul;

struct P {
    x: i32,
}

// a trait outside the crate, implemented for i32 with a struct of the crate
impl Mul<P> for i32 {
    type Output = i32;

    fn mul(self, p: P) -> i32 {
        self * p.x
    }
}

trait Double {
    fn double(&self) -> Self;
    fn triple(self) -> Self;
    fn make() -> Self;
}

impl Double for i32 {
    fn double(&self) -> i32 {
        *self * 2
    }

    fn triple(self) -> Self {
        self * 3
    }

    fn make() -> i32 {
        11
    }
}

trait Flip {
    fn flip(self) -> Self;
}

impl Flip for bool {
    fn flip(self) -> bool {
        !self
    }
}

trait Code {
    fn code(&self) -> u32;
}

impl Code for char {
    fn code(&self) -> u32 {
        7
    }
}

impl Code for str {
    fn code(&self) -> u32 {
        9
    }
}

trait Sides {
    fn sides(&self) -> i32 {
        4
    }
}

// the default method of the trait
impl Sides for u8 {}

impl Sides for f64 {
    fn sides(&self) -> i32 {
        3
    }
}

fn main() {
    let p = P { x: 3 };
    // operator overloading is not modeled: an unknown value
    let a = 2 * p;
    let q = P { x: 4 };
    // the type of a receiver must be known in Rust (e.g., not {integer})
    let m: i32 = 2;
    let b = m.mul(q); // 8
    let x: i32 = 5;
    let c = x.double(); // 10
    let d = x.triple(); // 15
    let e = i32::triple(7); // 21
    let f = i32::make(); // 11
    // a method of the standard library
    let g = x.abs(); // 5
    let t = true;
    let mut h = 0;
    if t.flip() {
        h = 1;
    } else {
        h = 2;
    }
    // h is 1 or 2, as booleans are not tracked by intervals
    let ch = 'x';
    let i = ch.code(); // 7
    let j = "abc".code(); // 9
    let n = 3 as u8;
    let k = n.sides(); // 4
    let y: f64 = 2.5;
    let l = y.sides(); // 3
}
