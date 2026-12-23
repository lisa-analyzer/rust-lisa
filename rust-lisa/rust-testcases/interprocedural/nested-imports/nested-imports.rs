mod geometry {
    pub fn area(k: i32) -> i32 {
        k * k
    }

    pub mod shapes {
        pub fn side() -> i32 {
            3
        }

        pub fn top() -> i32 {
            4
        }

        pub mod deep {
            pub fn bottom() -> i32 {
                5
            }
        }
    }

    pub mod colors {
        pub fn red() -> i32 {
            6
        }
    }
}

mod util {
    pub fn max(a: i32, b: i32) -> i32 {
        100
    }
}

use geometry::{
    area,
    colors::*,
    shapes::{self as s, deep::bottom as low, side},
};
use std::{cmp::max, mem};

fn main() {
    let a = area(2); // 4
    let b = side(); // 3
    let c = s::top(); // 4
    let d = low(); // 5
    let e = red(); // 6
    let f = max(1, 2); // 2, not util::max
}
