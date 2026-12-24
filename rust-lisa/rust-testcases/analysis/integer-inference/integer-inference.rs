// an integer literal without a suffix has the type that Rust infers for it
// from the declared type, the parameter, the assigned place, the field, the
// element type or the return type, which gives the size and the signedness of
// its complement

struct B {
    v: u8,
}

fn flip(x: u8) -> u8 {
    !x
}

fn five() -> u8 {
    5
}

fn main() {
    let x: u8 = 5;
    let a = !x; // 250
    let y: i8 = 5;
    let b = !y; // -6
    let c = flip(5); // 250
    let mut q: u16 = 0;
    q = 5;
    let d = !q; // 65530
    let e = !five(); // 250
    let s = B { v: 5 };
    let f = !s.v; // 250
    let arr: [u8; 2] = [5, 6];
    let g = !arr[0]; // 250
    let z: u64 = 1 << 40;
    let h = !z; // 18446742974197923839
    // -6, as w is an i32, while the analysis does not infer it (a later use
    // might give it another type): an unknown value
    let w = 5;
    let i = !w;
    let r = 1;
}
