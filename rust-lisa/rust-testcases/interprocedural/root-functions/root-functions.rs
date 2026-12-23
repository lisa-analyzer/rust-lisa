// functions of the crate root with the same names as associated functions of
// an impl block and of a trait

struct S {
    n: i32,
}

impl S {
    fn make() -> i32 {
        50
    }

    fn twice(&self) -> i32 {
        // the function of the crate root
        make() * 2
    }
}

trait T {
    fn base() -> i32 {
        10
    }
}

impl T for S {}

fn make() -> i32 {
    5
}

fn base() -> i32 {
    1
}

mod m {
    use super::make;

    pub fn get() -> i32 {
        make()
    }
}

fn main() {
    // the functions of the crate root
    let a = make(); // 5
    let b = base(); // 1
    let c = m::get(); // 5
    let s = S { n: 0 };
    let d = s.twice(); // 10

    // the associated functions
    let e = S::make(); // 50
    let f = S::base(); // 10
}
