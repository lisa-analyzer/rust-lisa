// calls passing an empty array to a function taking one

fn or_default(a: [i32; 0], d: i32) -> i32 {
    d // an empty array has no element to yield
}

fn main() {
    let x = or_default([], 7); // 7
    let e: [i32; 0] = [];
    let y = or_default(e, 8); // 8
    let z = 1;
}
