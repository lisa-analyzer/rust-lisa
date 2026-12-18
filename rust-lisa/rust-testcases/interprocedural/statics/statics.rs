struct P {
	x : i32,
	y : i32
}

const ORIGIN : P = P { x : 1, y : 2 };
static PAIR : (i32, i32) = (3, 4);
static ARR : [i32; 3] = [5, 6, 7];
static mut MOVED : P = P { x : 0, y : 0 };
static mut COUNT : i32 = 0;

mod geometry {
	pub struct Q {
		pub v : i32
	}

	pub const UNIT : Q = Q { v : 9 };

	pub mod inner {
		pub static LIMITS : (i32, i32) = (10, 20);
	}
}

fn read() -> i32 {
	ORIGIN.y + PAIR.0
}

fn bump() {
	unsafe {
		MOVED.x = MOVED.x + 1;
		COUNT = COUNT + 2;
	}
}

// the constants and the statics are set before running main
fn main() {
	let a = ORIGIN.x; // 1
	let b = PAIR.1; // 4
	let c = ARR[2]; // 7
	let d = read(); // 5
	let mut o = ORIGIN;
	o.x = 10;
	let e = ORIGIN.x; // 1
	let f = geometry::UNIT.v; // 9
	let g = geometry::inner::LIMITS.1; // 20
	bump();
	bump();
	let mut h = 0;
	let mut i = 0;
	unsafe {
		h = MOVED.x; // 2
		i = COUNT; // 4
	}
}
