// the shifts of an integer by an integer of any type, yielding an integer of
// the type of the shifted one

fn main() {
    let x = 20 as u8;
    let y = 2 as i32;
    let a = x << y; // 80, a u8
    let b = x >> y; // 5, a u8
    let c = x >> (1 as u64); // 10
    let z = 3 as i64;
    let d = 1 << z; // 8
    let r = &y;
    let e = x << r; // 80
    let f = 1; // 1
}
