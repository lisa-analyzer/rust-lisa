// the operators on structs, tuples, arrays and enums call a method of a trait
// of std::ops or std::cmp (e.g., add of Add, eq of PartialEq), as they are
// overloaded, which is not modeled: they yield an unknown value

use std::ops::{Add, Sub};

#[derive(PartialEq, PartialOrd)]
struct P {
    x: i32,
}

impl Add<i32> for P {
    type Output = P;

    fn add(self, k: i32) -> P {
        P { x: self.x + k }
    }
}

impl Sub for P {
    type Output = i32;

    fn sub(self, q: P) -> i32 {
        self.x - q.x
    }
}

#[derive(PartialEq)]
enum Color {
    Red,
    Green,
}

fn main() {
    // the comparisons compare the values, not where they are: both branches
    // are feasible
    let p = P { x: 1 };
    let q = P { x: 1 };
    let mut a = 0;
    if p == q {
        a = 1;
    } else {
        a = 2;
    }
    // a is 1 or 2
    let mut b = 0;
    if &p != &q {
        b = 1;
    } else {
        b = 2;
    }
    // b is 1 or 2
    let t = (1, 2);
    let mut c = 0;
    if t == (1, 2) {
        c = 1;
    } else {
        c = 2;
    }
    // c is 1 or 2
    let w = [1, 2];
    let mut d = 0;
    if w <= [1, 2] {
        d = 1;
    } else {
        d = 2;
    }
    // d is 1 or 2
    let k = Color::Red;
    let mut e = 0;
    if k == Color::Red {
        e = 1;
    } else {
        e = 2;
    }
    // e is 1 or 2

    // the arithmetic operators
    let r = p + 1; // unknown (P { x: 2 })
    let f = r.x; // unknown (2)
    let g = P { x: 5 } - q; // unknown (4)
    let h = 1; // 1
}
