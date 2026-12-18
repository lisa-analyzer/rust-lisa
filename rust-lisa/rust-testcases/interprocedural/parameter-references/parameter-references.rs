struct Point {
	x : i32,
	y : i32
}

fn read(v : i32) -> i32 {
	let p = &v;
	*p
}

fn write(mut v : i32) -> i32 {
	let p = &mut v;
	*p = 5;
	v
}

fn set(r : &mut i32) {
	*r = 3;
}

fn call(mut v : i32) -> i32 {
	set(&mut v);
	v
}

fn move_right(mut p : Point) -> i32 {
	let q = &mut p;
	q.x = 10;
	p.x + p.y
}

fn main() {
	let a = read(8); // 8
	let b = write(9); // 5
	let c = call(1); // 3
	let d = move_right(Point { x : 1, y : 2 }); // 12
}
