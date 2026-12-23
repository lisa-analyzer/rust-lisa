// calls by their names to functions the crate does not declare, while a module
// of the crate declares functions with the same names

extern "C" {
    fn abs(input: i32) -> i32;
}

mod m {
    pub fn drop(x: i32) -> i32 {
        42
    }

    pub fn abs(x: i32) -> i32 {
        100
    }

    pub fn max(a: i32, b: i32) -> i32 {
        7
    }

    // re-exported by a use declaration
    pub use self::n::f;

    pub mod n {
        pub fn f() -> i32 {
            8
        }
    }
}

mod r {
    // re-exported by a glob import
    pub use self::s::*;

    pub mod s {
        // the parent, importing this module by a glob import
        use super::*;

        pub fn g() -> i32 {
            9
        }
    }
}

use m::f;
use r::*;
use std::cmp::*;

fn main() {
    // the drop of the prelude
    let d = drop(5);

    // the extern function
    let mut a = 0;
    unsafe {
        a = abs(-3);
    }

    // the max of std::cmp, imported by a glob import and modeled by a library
    let c = max(1, 2); // 2, not m::max

    // functions of the crate, re-exported
    let x = f(); // 8
    let y = g(); // 9
}
