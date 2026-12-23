// constants of the integer types (isize and usize are the ones of a 64-bit
// target)

use std::process;

const LIMIT: i32 = i32::MAX - 1;

fn main() {
    let a = i32::MAX; // 2147483647
    let b = i32::MIN; // -2147483648
    let c = u8::MAX; // 255
    let d = i8::MIN + 1; // -127
    let e = u32::BITS; // 32
    let f = i64::MAX; // 9223372036854775807
    let g = isize::MIN; // -9223372036854775808
    let h = LIMIT; // 2147483646

    // a value that does not fit in 64 bits: an unknown value
    let i = u64::MAX;

    let k = process::id() as i32;
    let mut j = 0;
    if k < i32::MAX {
        j = 1;
    }
    let l = j; // 0 or 1
}
