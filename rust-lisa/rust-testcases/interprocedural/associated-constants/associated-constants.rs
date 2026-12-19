// the associated constants can be used before their impl blocks
fn sides() -> i32 {
	Square::SIDES + Square::DOUBLE
}

fn main() {
	let a = Square::SIDES; // 4
	let b = sides(); // 12
	let c = Square::ORIGIN.x; // 3
	let d = Square::area(); // 16
	let e = Triangle::SIDES; // 3
	let f = Hexagon::SIDES; // 6
	let g = Hexagon::TWICE; // 12
	let h = Triangle::TWICE; // 12
}

struct P {
	x : i32
}

struct Square {
	side : i32
}

impl Square {
	const SIDES : i32 = 4;
	const DOUBLE : i32 = Self::SIDES * 2;
	const ORIGIN : P = P { x : 3 };

	fn area() -> i32 {
		Self::SIDES * Self::SIDES
	}
}

trait Shape {
	const SIDES : i32 = 6;
	const TWICE : i32 = 6 * 2;
}

struct Triangle {
	side : i32
}

// overrides the default value of a constant
impl Shape for Triangle {
	const SIDES : i32 = 3;
}

struct Hexagon {
	side : i32
}

// uses the default values
impl Shape for Hexagon {}
