mod m {
    pub fn f(k: i32) -> i32 {
        k + 1
    }
}

use m::*;
use std::cmp::*;
use std::collections::*;

fn main() {
    // names outside the crate, imported by glob imports: a function modeled
    // by a library, and an unknown value
    let d = max(1, 2); // 2
    let h: HashMap<i32, i32> = HashMap::new();

    // a function of the crate, imported by a glob import
    let c = f(2); // 3
}
