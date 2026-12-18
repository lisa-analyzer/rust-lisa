const MAX: i32 = 10;
static BASE: i32 = 3;
const NEG: i64 = -5;
const FLAG: bool = true;
const LETTER: char = 'a';
const SUM: i32 = MAX + 1;
static mut COUNTER: i32 = 0;

mod limits {
	pub const LOW: i32 = 1;

	pub mod inner {
		pub const HIGH: i32 = 100;

		pub fn range() -> i32 {
			HIGH - super::LOW
		}
	}
}

use limits::inner::HIGH;

fn next() -> i32 {
	MAX + 1
}

fn main() {
	let a = MAX; // 10
	let b = BASE; // 3
	let c = NEG; // -5
	let d = FLAG; // true
	let e = LETTER; // 97
	let f = SUM; // unknown
	let g = limits::LOW; // 1
	let h = limits::inner::HIGH; // 100
	let i = HIGH; // 100
	let j = crate::MAX; // 10
	let k = next(); // 11
	let l = limits::inner::range(); // 99
	let m = MAX + BASE; // 13
	unsafe {
		COUNTER = COUNTER + 1; // unknown
	}
}
