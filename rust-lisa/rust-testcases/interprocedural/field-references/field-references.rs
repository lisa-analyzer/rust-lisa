struct Point {
	x : i32,
	y : i32
}

fn set(v : &mut i32) {
	*v = 7;
}

fn move_right(p : &mut Point) {
	let x = &mut p.x;
	*x = *x + 1;
}

fn main() {
	let mut t = (1, 2);
	set(&mut t.1);
	let a = t.1; // 7

	let mut p = Point { x: 4, y: 5 };
	set(&mut p.y);
	move_right(&mut p);
	let b = p.x; // 5
	let c = p.y; // 7
}
