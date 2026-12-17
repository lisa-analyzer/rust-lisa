trait Shape {
	const SIDES: i32;
	const NAME: i32 = 3;
	fn sides(&self) -> i32;
}

struct Square {
	l : i32
}

impl Shape for Square {
	const SIDES: i32 = 4;
	fn sides(&self) -> i32 {
		4
	}
}

fn main() {
	let s = Square { l: 1 };
	let n = s.sides();
}
