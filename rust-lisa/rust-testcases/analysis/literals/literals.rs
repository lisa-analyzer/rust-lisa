fn main() {
	let a = 0xff; // 255
	let b = 0o17; // 15
	let c = 0b101; // 5
	let d = 1_000_000; // 1000000
	let e = 5u8; // 5, u8
	let f = 0x_ff_i64; // 255, i64
	let g = 3000000000; // 3000000000
	let h = 0xFFFF_FFFF_FFFF_FFFFu64; // 18446744073709551615, beyond i64
	let i = 7u128; // 7, u128
	let j = 2.5e1; // 25
	let k = 1_000.5_f32; // 1000.5, f32
	let l = b'a'; // 97, u8
	let m = b'\xff'; // 255, u8
	let n = 'q'; // 113
	let o = '\n'; // 10
	let p = '\''; // 39
	let q = '\x41'; // 65
	let r = '\u{1F600}'; // 128512
	let s = "a\"b\tc\\";
	let t = "one \
	         two";
	let u = r#"raw "\n""#;
	let v = e + 3; // 8
	let w = b"abca"; // &[97, 98, 99, 97]
	let x = w[3]; // 97
	let y = b"x\n\x41\"\
	          z"; // &[120, 10, 65, 34, 122]
	let z = y[4]; // 122
	let aa = br#"a"b"#; // &[97, 34, 98]
	let ab = aa[1]; // 34
	let ac = b""; // &[]
}
