fn set(r : &mut i32, v : i32) {
	*r = v;
}

// the value of the last expression of a block is returned when the block
// ends the function
fn sign(a : i32) -> i32 {
	if a > 0 {
		let p = 1;
		p
	} else if a < 0 {
		-1
	} else {
		0
	}
}

fn nested(a : i32) -> i32 {
	let b = a + 1;
	if b > 0 {
		if b > 10 {
			100
		} else {
			b
		}
	} else {
		0
	}
}

fn block(a : i32) -> i32 {
	{
		let c = a * 3;
		c
	}
}

fn unsafe_block(a : i32) -> i32 {
	unsafe {
		let d = a + 2;
		d
	}
}

fn arms(a : i32) -> i32 {
	match a {
		1 => {
			let e = 10;
			e
		}
		_ => {
			20
		}
	}
}

fn early(a : i32) -> i32 {
	if a > 5 {
		let f = 50;
		return f
	}
	a
}

// otherwise, it is just evaluated
fn main() {
	let mut o = 0;
	if o == 0 {
		set(&mut o, 5)
	}
	let a = o; // 5
	{
		let v = 7;
		set(&mut o, v)
	}
	let b = o; // 7
	match b {
		7 => {
			set(&mut o, 3)
		}
		_ => {
			set(&mut o, 4)
		}
	}
	let c = o; // 3
	unsafe {
		set(&mut o, 9)
	}
	let d = o; // 9
	let mut i = 0;
	while i < 3 {
		i += 1
	}
	let e = i; // 3
	let f = sign(5); // 1
	let g = sign(-5); // -1
	let h = nested(3); // 4
	let j = block(2); // 6
	let k = unsafe_block(1); // 3
	let l = arms(1); // 10
	let m = arms(2); // 20
	let n = early(7); // 50
	let p = early(1); // 1
}
