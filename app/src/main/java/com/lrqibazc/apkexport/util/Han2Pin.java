package com.lrqibazc.apkexport.util;

import java.io.UnsupportedEncodingException;

/**
 * 汉字转化为拼音
 */
public class Han2Pin{
	private static final int[] pyvalue = new int[] {-20319, -20317, -20304, -20295, -20292, -20283, -20265, -20257, -20242, -20230, -20051, -20036, -20032,
			-20026, -20002, -19990, -19986, -19982, -19976, -19805, -19784, -19775, -19774, -19763, -19756, -19751, -19746, -19741, -19739, -19728,
			-19725, -19715, -19540, -19531, -19525, -19515, -19500, -19484, -19479, -19467, -19289, -19288, -19281, -19275, -19270, -19263, -19261,
			-19249, -19243, -19242, -19238, -19235, -19227, -19224, -19218, -19212, -19038, -19023, -19018, -19006, -19003, -18996, -18977, -18961,
			-18952, -18783, -18774, -18773, -18763, -18756, -18741, -18735, -18731, -18722, -18710, -18697, -18696, -18526, -18518, -18501, -18490,
			-18478, -18463, -18448, -18447, -18446, -18239, -18237, -18231, -18220, -18211, -18201, -18184, -18183, -18181, -18012, -17997, -17988,
			-17970, -17964, -17961, -17950, -17947, -17931, -17928, -17922, -17759, -17752, -17733, -17730, -17721, -17703, -17701, -17697, -17692,
			-17683, -17676, -17496, -17487, -17482, -17468, -17454, -17433, -17427, -17417, -17202, -17185, -16983, -16970, -16942, -16915, -16733,
			-16708, -16706, -16689, -16664, -16657, -16647, -16474, -16470, -16465, -16459, -16452, -16448, -16433, -16429, -16427, -16423, -16419,
			-16412, -16407, -16403, -16401, -16393, -16220, -16216, -16212, -16205, -16202, -16187, -16180, -16171, -16169, -16158, -16155, -15959,
			-15958, -15944, -15933, -15920, -15915, -15903, -15889, -15878, -15707, -15701, -15681, -15667, -15661, -15659, -15652, -15640, -15631,
			-15625, -15454, -15448, -15436, -15435, -15419, -15416, -15408, -15394, -15385, -15377, -15375, -15369, -15363, -15362, -15183, -15180,
			-15165, -15158, -15153, -15150, -15149, -15144, -15143, -15141, -15140, -15139, -15128, -15121, -15119, -15117, -15110, -15109, -14941,
			-14937, -14933, -14930, -14929, -14928, -14926, -14922, -14921, -14914, -14908, -14902, -14894, -14889, -14882, -14873, -14871, -14857,
			-14678, -14674, -14670, -14668, -14663, -14654, -14645, -14630, -14594, -14429, -14407, -14399, -14384, -14379, -14368, -14355, -14353,
			-14345, -14170, -14159, -14151, -14149, -14145, -14140, -14137, -14135, -14125, -14123, -14122, -14112, -14109, -14099, -14097, -14094,
			-14092, -14090, -14087, -14083, -13917, -13914, -13910, -13907, -13906, -13905, -13896, -13894, -13878, -13870, -13859, -13847, -13831,
			-13658, -13611, -13601, -13406, -13404, -13400, -13398, -13395, -13391, -13387, -13383, -13367, -13359, -13356, -13343, -13340, -13329,
			-13326, -13318, -13147, -13138, -13120, -13107, -13096, -13095, -13091, -13076, -13068, -13063, -13060, -12888, -12875, -12871, -12860,
			-12858, -12852, -12849, -12838, -12831, -12829, -12812, -12802, -12607, -12597, -12594, -12585, -12556, -12359, -12346, -12320, -12300,
			-12120, -12099, -12089, -12074, -12067, -12058, -12039, -11867, -11861, -11847, -11831, -11798, -11781, -11604, -11589, -11536, -11358,
			-11340, -11339, -11324, -11303, -11097, -11077, -11067, -11055, -11052, -11045, -11041, -11038, -11024, -11020, -11019, -11018, -11014,
			-10838, -10832, -10815, -10800, -10790, -10780, -10764, -10587, -10544, -10533, -10519, -10331, -10329, -10328, -10322, -10315, -10309,
			-10307, -10296, -10281, -10274, -10270, -10262, -10260, -10256, -10254};
	// 全拼
	private static final String[] pystr = new String[] {"a", "ai", "an", "ang", "ao", "ba", "bai", "ban", "bang", "bao", "bei", "ben", "beng", "bi", "bian",
			"biao", "bie", "bin", "bing", "bo", "bu", "ca", "cai", "can", "cang", "cao", "ce", "ceng", "cha", "chai", "chan", "chang", "chao", "che",
			"chen", "cheng", "chi", "chong", "chou", "chu", "chuai", "chuan", "chuang", "chui", "chun", "chuo", "ci", "cong", "cou", "cu", "cuan",
			"cui", "cun", "cuo", "da", "dai", "dan", "dang", "dao", "de", "deng", "di", "dian", "diao", "die", "ding", "diu", "dong", "dou", "du",
			"duan", "dui", "dun", "duo", "e", "en", "er", "fa", "fan", "fang", "fei", "fen", "feng", "fo", "fou", "fu", "ga", "gai", "gan", "gang",
			"gao", "ge", "gei", "gen", "geng", "gong", "gou", "gu", "gua", "guai", "guan", "guang", "gui", "gun", "guo", "ha", "hai", "han", "hang",
			"hao", "he", "hei", "hen", "heng", "hong", "hou", "hu", "hua", "huai", "huan", "huang", "hui", "hun", "huo", "ji", "jia", "jian",
			"jiang", "jiao", "jie", "jin", "jing", "jiong", "jiu", "ju", "juan", "jue", "jun", "ka", "kai", "kan", "kang", "kao", "ke", "ken",
			"keng", "kong", "kou", "ku", "kua", "kuai", "kuan", "kuang", "kui", "kun", "kuo", "la", "lai", "lan", "lang", "lao", "le", "lei", "leng",
			"li", "lia", "lian", "liang", "liao", "lie", "lin", "ling", "liu", "long", "lou", "lu", "lv", "luan", "lue", "lun", "luo", "ma", "mai",
			"man", "mang", "mao", "me", "mei", "men", "meng", "mi", "mian", "miao", "mie", "min", "ming", "miu", "mo", "mou", "mu", "na", "nai",
			"nan", "nang", "nao", "ne", "nei", "nen", "neng", "ni", "nian", "niang", "niao", "nie", "nin", "ning", "niu", "nong", "nu", "nv", "nuan",
			"nue", "nuo", "o", "ou", "pa", "pai", "pan", "pang", "pao", "pei", "pen", "peng", "pi", "pian", "piao", "pie", "pin", "ping", "po", "pu",
			"qi", "qia", "qian", "qiang", "qiao", "qie", "qin", "qing", "qiong", "qiu", "qu", "quan", "que", "qun", "ran", "rang", "rao", "re",
			"ren", "reng", "ri", "rong", "rou", "ru", "ruan", "rui", "run", "ruo", "sa", "sai", "san", "sang", "sao", "se", "sen", "seng", "sha",
			"shai", "shan", "shang", "shao", "she", "shen", "sheng", "shi", "shou", "shu", "shua", "shuai", "shuan", "shuang", "shui", "shun",
			"shuo", "si", "song", "sou", "su", "suan", "sui", "sun", "suo", "ta", "tai", "tan", "tang", "tao", "te", "teng", "ti", "tian", "tiao",
			"tie", "ting", "tong", "tou", "tu", "tuan", "tui", "tun", "tuo", "wa", "wai", "wan", "wang", "wei", "wen", "weng", "wo", "wu", "xi",
			"xia", "xian", "xiang", "xiao", "xie", "xin", "xing", "xiong", "xiu", "xu", "xuan", "xue", "xun", "ya", "yan", "yang", "yao", "ye", "yi",
			"yin", "ying", "yo", "yong", "you", "yu", "yuan", "yue", "yun", "za", "zai", "zan", "zang", "zao", "ze", "zei", "zen", "zeng", "zha",
			"zhai", "zhan", "zhang", "zhao", "zhe", "zhen", "zheng", "zhi", "zhong", "zhou", "zhu", "zhua", "zhuai", "zhuan", "zhuang", "zhui",
			"zhun", "zhuo", "zi", "zong", "zou", "zu", "zuan", "zui", "zun", "zuo"};
	// 小鹤双拼
	private static final String[] xiaohePY = new String[] {"aa", "ai", "an", "ah", "ao", "ba", "bd", "bj", "bh", "bc", "bw", "bf", "bg", "bi", "bm",
			"bn", "bp", "bb", "bk", "bo", "bu", "ca", "cd", "cj", "ch", "cc", "ce", "cg", "ia", "id", "ij", "ih", "ic", "ie",
			"if", "ig", "ii", "is", "iz", "iu", "ik", "ir", "il", "iv", "iy", "io", "ci", "cs", "cz", "cu", "cr",
			"cv", "cy", "co", "da", "dd", "dj", "dh", "dc", "de", "dg", "di", "dm", "dn", "dp", "dk", "dq", "ds", "dz", "du",
			"dr", "dv", "dy", "do", "ee", "en", "er", "fa", "fj", "fh", "fw", "ff", "fg", "fo", "fz", "fu", "ga", "gd", "gj", "gh",
			"gc", "ge", "gw", "gf", "gg", "gs", "gz", "gu", "gx", "gk", "gr", "gl", "gv", "gy", "go", "ha", "hd", "hj", "hh",
			"hc", "he", "hw", "hf", "hg", "hs", "hz", "hu", "hx", "hk", "hr", "hl", "hv", "hy", "ho", "ji", "jx", "jm",
			"jl", "jn", "jp", "jb", "jk", "js", "jq", "ju", "jr", "jt", "jy", "ka", "kd", "kj", "kh", "kc", "ke", "kf",
			"kg", "ks", "kz", "ku", "kx", "kk", "kr", "kl", "kv", "ky", "ko", "la", "ld", "lj", "lh", "lc", "le", "lw", "lg",
			"li", "lx", "lm", "ll", "ln", "lp", "lb", "lk", "lq", "ls", "lz", "lu", "lv", "lr", "lt", "ly", "lo", "ma", "md",
			"mj", "mh", "mc", "me", "mw", "mf", "mg", "mi", "mm", "mn", "mp", "mb", "mk", "mq", "mo", "mz", "mu", "na", "nd",
			"nj", "nh", "nc", "ne", "nw", "nf", "ng", "ni", "nm", "nl", "nn", "np", "nb", "nk", "nq", "ns", "nu", "nv", "nr",
			"nt", "no", "oo", "ou", "pa", "pd", "pj", "ph", "pc", "pw", "pf", "pg", "pi", "pm", "pn", "pp", "pb", "pk", "po", "pu",
			"qi", "qx", "qm", "ql", "qn", "qp", "qb", "qk", "qs", "qq", "qu", "qr", "qt", "qy", "rj", "rh", "rc", "re",
			"rf", "rg", "ri", "rs", "rz", "ru", "rr", "rv", "ry", "ro", "sa", "sd", "sj", "sh", "sc", "se", "sf", "sg", "ua",
			"ud", "uj", "uh", "uc", "ue", "uf", "ug", "ui", "uz", "uu", "ux", "uk", "ur", "ul", "uv", "uy",
			"uo", "si", "ss", "sz", "su", "sr", "sv", "sy", "so", "ta", "td", "tj", "th", "tc", "te", "tg", "ti", "tm", "tn",
			"tp", "tk", "ts", "tz", "tu", "tr", "tv", "ty", "to", "wa", "wd", "wj", "wh", "ww", "wf", "wg", "wo", "wu", "xi",
			"xx", "xm", "xl", "xn", "xp", "xb", "xk", "xs", "xq", "xu", "xr", "xt", "xy", "ya", "yj", "yh", "yc", "ye", "yi",
			"yb", "yk", "yo", "ys", "yz", "yu", "yr", "yt", "yy", "za", "zd", "zj", "zh", "zc", "ze", "zw", "zf", "zg", "va",
			"vd", "vj", "vh", "vc", "ve", "vf", "vg", "vi", "vs", "vz", "vu", "vx", "vk", "vr", "vl", "vv",
			"vy", "vo", "zi", "zs", "zz", "zu", "zr", "zv", "zy", "zo"};
	// 自然码双拼
	private static final String[] ziranmaPY = new String[] {"aa", "ai", "an", "ah", "ao", "ba", "bl", "bj", "bh", "bk", "bz", "bf", "bg", "bi", "bm",
			"bc", "bx", "bn", "by", "bo", "bu", "ca", "cl", "cj", "ch", "ck", "ce", "cg", "ia", "il", "ij", "ih", "ik", "ie",
			"if", "ig", "ii", "is", "ib", "iu", "iy", "ir", "id", "iv", "ip", "io", "ci", "cs", "cb", "cu", "cr",
			"cv", "cp", "co", "da", "dl", "dj", "dh", "dk", "de", "dg", "di", "dm", "dc", "dx", "dy", "dq", "ds", "db", "du",
			"dr", "dv", "dp", "do", "ee", "en", "er", "fa", "fj", "fh", "fz", "ff", "fg", "fo", "fb", "fu", "ga", "gl", "gj", "gh",
			"gk", "ge", "gz", "gf", "gg", "gs", "gb", "gu", "gw", "gy", "gr", "gd", "gv", "gp", "go", "ha", "hl", "hj", "hh",
			"hk", "he", "hz", "hf", "hg", "hs", "hb", "hu", "hw", "hy", "hr", "hd", "hv", "hp", "ho", "ji", "jw", "jm",
			"jd", "jc", "jx", "jn", "jy", "js", "jq", "ju", "jr", "jt", "jp", "ka", "kl", "kj", "kh", "kk", "ke", "kf",
			"kg", "ks", "kb", "ku", "kw", "ky", "kr", "kd", "kv", "kp", "ko", "la", "ll", "lj", "lh", "lk", "le", "lz", "lg",
			"li", "lw", "lm", "ld", "lc", "lx", "ln", "ly", "lq", "ls", "lb", "lu", "lv", "lr", "lt", "lp", "lo", "ma", "ml",
			"mj", "mh", "mk", "me", "mz", "mf", "mg", "mi", "mm", "mc", "mx", "mn", "my", "mq", "mo", "mb", "mu", "na", "nl",
			"nj", "nh", "nk", "ne", "nz", "nf", "ng", "ni", "nm", "nd", "nc", "nx", "nn", "ny", "nq", "ns", "nu", "nv", "nr",
			"nt", "no", "oo", "ou", "pa", "pl", "pj", "ph", "pk", "pz", "pf", "pg", "pi", "pm", "pc", "px", "pn", "py", "po", "pu",
			"qi", "qw", "qm", "qd", "qc", "qx", "qn", "qy", "qs", "qq", "qu", "qr", "qt", "qp", "rj", "rh", "rk", "re",
			"rf", "rg", "ri", "rs", "rb", "ru", "rr", "rv", "rp", "ro", "sa", "sl", "sj", "sh", "sk", "se", "sf", "sg", "ua",
			"ul", "uj", "uh", "uk", "ue", "uf", "ug", "ui", "ub", "uu", "uw", "uy", "ur", "ud", "uv", "up",
			"uo", "si", "ss", "sb", "su", "sr", "sv", "sp", "so", "ta", "tl", "tj", "th", "tk", "te", "tg", "ti", "tm", "tc",
			"tx", "ty", "ts", "tb", "tu", "tr", "tv", "tp", "to", "wa", "wl", "wj", "wh", "wz", "wf", "wg", "wo", "wu", "xi",
			"xw", "xm", "xd", "xc", "xx", "xn", "xy", "xs", "xq", "xu", "xr", "xt", "xp", "ya", "yj", "yh", "yk", "ye", "yi",
			"yn", "yy", "yo", "ys", "yb", "yu", "yr", "yt", "yp", "za", "zl", "zj", "zh", "zk", "ze", "zz", "zf", "zg", "va",
			"vl", "vj", "vh", "vk", "ve", "vf", "vg", "vi", "vs", "vb", "vu", "vw", "vy", "vr", "vd", "vv",
			"vp", "vo", "zi", "zs", "zb", "zu", "zr", "zv", "zp", "zo"};
	// 微软双拼 及 搜狗双拼 Z键代替
	private static final String[] weiruanPY = new String[] {"oa", "ol", "oj", "oh", "ok", "ba", "bl", "bj", "bh", "bk", "bz", "bf", "bg", "bi", "bm",
			"bc", "bx", "bn", "bz", "bo", "bu", "ca", "cl", "cj", "ch", "ck", "ce", "cg", "ia", "il", "ij", "ih", "ik", "ie",
			"if", "ig", "ii", "is", "ib", "iu", "iy", "ir", "id", "iv", "ip", "io", "ci", "cs", "cb", "cu", "cr",
			"cv", "cp", "co", "da", "dl", "dj", "dh", "dk", "de", "dg", "di", "dm", "dc", "dx", "dz", "dq", "ds", "db", "du",
			"dr", "dv", "dp", "do", "oe", "of", "or", "fa", "fj", "fh", "fz", "ff", "fg", "fo", "fb", "fu", "ga", "gl", "gj", "gh",
			"gk", "ge", "gz", "gf", "gg", "gs", "gb", "gu", "gw", "gy", "gr", "gd", "gv", "gp", "go", "ha", "hl", "hj", "hh",
			"hk", "he", "hz", "hf", "hg", "hs", "hb", "hu", "hw", "hy", "hr", "hd", "hv", "hp", "ho", "ji", "jw", "jm",
			"jd", "jc", "jx", "jn", "jz", "js", "jq", "ju", "jr", "jt", "jp", "ka", "kl", "kj", "kh", "kk", "ke", "kf",
			"kg", "ks", "kb", "ku", "kw", "ky", "kr", "kd", "kv", "kp", "ko", "la", "ll", "lj", "lh", "lk", "le", "lz", "lg",
			"li", "lw", "lm", "ld", "lc", "lx", "ln", "lz", "lq", "ls", "lb", "lu", "lv", "lr", "lt", "lp", "lo", "ma", "ml",
			"mj", "mh", "mk", "me", "mz", "mf", "mg", "mi", "mm", "mc", "mx", "mn", "mz", "mq", "mo", "mb", "mu", "na", "nl",
			"nj", "nh", "nk", "ne", "nz", "nf", "ng", "ni", "nm", "nd", "nc", "nx", "nn", "nz", "nq", "ns", "nu", "nv", "nr",
			"nt", "no", "oo", "ob", "pa", "pl", "pj", "ph", "pk", "pz", "pf", "pg", "pi", "pm", "pc", "px", "pn", "pz", "po", "pu",
			"qi", "qw", "qm", "qd", "qc", "qx", "qn", "qz", "qs", "qq", "qu", "qr", "qt", "qp", "rj", "rh", "rk", "re",
			"rf", "rg", "ri", "rs", "rb", "ru", "rr", "rv", "rp", "ro", "sa", "sl", "sj", "sh", "sk", "se", "sf", "sg", "ua",
			"ul", "uj", "uh", "uk", "ue", "uf", "ug", "ui", "ub", "uu", "uw", "uy", "ur", "ud", "uv", "up",
			"uo", "si", "ss", "sb", "su", "sr", "sv", "sp", "so", "ta", "tl", "tj", "th", "tk", "te", "tg", "ti", "tm", "tc",
			"tx", "tz", "ts", "tb", "tu", "tr", "tv", "tp", "to", "wa", "wl", "wj", "wh", "wz", "wf", "wg", "wo", "wu", "xi",
			"xw", "xm", "xd", "xc", "xx", "xn", "xz", "xs", "xq", "xu", "xr", "xt", "xp", "ya", "yj", "yh", "yk", "ye", "yi",
			"yn", "yz", "yo", "ys", "yb", "yu", "yr", "yt", "yp", "za", "zl", "zj", "zh", "zk", "ze", "zz", "zf", "zg", "va",
			"vl", "vj", "vh", "vk", "ve", "vf", "vg", "vi", "vs", "vb", "vu", "vw", "vy", "vr", "vd", "vv",
			"vp", "vo", "zi", "zs", "zb", "zu", "zr", "zv", "zp", "zo"};
	// 智能ABC双拼
	private static final String[] zhinengabcPY = new String[] {"oa", "ol", "oj", "oh", "ok", "ba", "bl", "bj", "bh", "bk", "bq", "bf", "bg", "bi", "bw",
			"bz", "bx", "bc", "by", "bo", "bu", "ca", "cl", "cj", "ch", "ck", "ce", "cg", "ea", "el", "ej", "eh", "ek", "ee",
			"ef", "eg", "ei", "es", "eb", "eu", "ec", "ep", "et", "em", "en", "eo", "ci", "cs", "cb", "cu", "cp",
			"cm", "cn", "co", "da", "dl", "dj", "dh", "dk", "de", "dg", "di", "dw", "dz", "dx", "dy", "dr", "ds", "db", "du",
			"dp", "dm", "dn", "do", "oe", "of", "or", "fa", "fj", "fh", "fq", "ff", "fg", "fo", "fb", "fu", "ga", "gl", "gj", "gh",
			"gk", "ge", "gq", "gf", "gg", "gs", "gb", "gu", "gd", "gc", "gp", "gt", "gm", "gn", "go", "ha", "hl", "hj", "hh",
			"hk", "he", "hq", "hf", "hg", "hs", "hb", "hu", "hd", "hc", "hp", "ht", "hm", "hn", "ho", "ji", "jd", "jw",
			"jt", "jz", "jx", "jc", "jy", "js", "jr", "ju", "jp", "jm", "jn", "ka", "kl", "kj", "kh", "kk", "ke", "kf",
			"kg", "ks", "kb", "ku", "kd", "kc", "kp", "kt", "km", "kn", "ko", "la", "ll", "lj", "lh", "lk", "le", "lq", "lg",
			"li", "ld", "lw", "lt", "lz", "lx", "lc", "ly", "lr", "ls", "lb", "lu", "lv", "lp", "lm", "ln", "lo", "ma", "ml",
			"mj", "mh", "mk", "me", "mq", "mf", "mg", "mi", "mw", "mz", "mx", "mc", "my", "mr", "mo", "mb", "mu", "na", "nl",
			"nj", "nh", "nk", "ne", "nq", "nf", "ng", "ni", "nw", "nt", "nz", "nx", "nc", "ny", "nr", "ns", "nu", "nv", "np",
			"nm", "no", "oo", "ob", "pa", "pl", "pj", "ph", "pk", "pq", "pf", "pg", "pi", "pw", "pz", "px", "pc", "py", "po", "pu",
			"qi", "qd", "qw", "qt", "qz", "qx", "qc", "qy", "qs", "qr", "qu", "qp", "qm", "qn", "rj", "rh", "rk", "re",
			"rf", "rg", "ri", "rs", "rb", "ru", "rp", "rm", "rn", "ro", "sa", "sl", "sj", "sh", "sk", "se", "sf", "sg", "va",
			"vl", "vj", "vh", "vk", "ve", "vf", "vg", "vi", "vb", "vu", "vd", "vc", "vp", "vt", "vm", "vn",
			"vo", "si", "ss", "sb", "su", "sp", "sm", "sn", "so", "ta", "tl", "tj", "th", "tk", "te", "tg", "ti", "tw", "tz",
			"tx", "ty", "ts", "tb", "tu", "tp", "tm", "tn", "to", "wa", "wl", "wj", "wh", "wq", "wf", "wg", "wo", "wu", "xi",
			"xd", "xw", "xt", "xz", "xx", "xc", "xy", "xs", "xr", "xu", "xp", "xm", "xn", "ya", "yj", "yh", "yk", "ye", "yi",
			"yc", "yy", "yo", "ys", "yb", "yu", "yp", "ym", "yn", "za", "zl", "zj", "zh", "zk", "ze", "zq", "zf", "zg", "aa",
			"al", "aj", "ah", "ak", "ae", "af", "ag", "ai", "as", "ab", "au", "ad", "ac", "ap", "at", "am",
			"an", "ao", "zi", "zs", "zb", "zu", "zp", "zm", "zn", "zo"};
	// 拼音加加双拼
	private static final String[] jiajiaPY = new String[] {"aa", "as", "af", "ag", "ad", "ba", "bs", "bf", "bg", "bd", "bw", "br", "bt", "bi", "bj",
			"bk", "bm", "bl", "bq", "bo", "bu", "ca", "cs", "cf", "cg", "cd", "ce", "ct", "ua", "us", "uf", "ug", "ud", "ue",
			"ur", "ut", "ui", "uy", "up", "uu", "ux", "uc", "uh", "uv", "uz", "uo", "ci", "cy", "cp", "cu", "cc",
			"cv", "cz", "co", "da", "ds", "df", "dg", "dd", "de", "dt", "di", "dj", "dk", "dm", "dq", "dn", "dy", "dp", "du",
			"dc", "dv", "dz", "do", "ee", "er", "eq", "fa", "ff", "fg", "fw", "fr", "ft", "fo", "fp", "fu", "ga", "gs", "gf", "gg",
			"gd", "ge", "gw", "gr", "gt", "gy", "gp", "gu", "gb", "gx", "gc", "gh", "gv", "gz", "go", "ha", "hs", "hf", "hg",
			"hd", "he", "hw", "hr", "ht", "hy", "hp", "hu", "hb", "hx", "hc", "hh", "hv", "hz", "ho", "ji", "jb", "jj",
			"jh", "jk", "jm", "jl", "jq", "jy", "jn", "ju", "jc", "jx", "jz", "ka", "ks", "kf", "kg", "kd", "ke", "kr",
			"kt", "ky", "kp", "ku", "kb", "kx", "kc", "kh", "kv", "kz", "ko", "la", "ls", "lf", "lg", "ld", "le", "lw", "lt",
			"li", "lb", "lj", "lh", "lk", "lm", "ll", "lq", "ln", "ly", "lp", "lu", "lv", "lc", "lx", "lz", "lo", "ma", "ms",
			"mf", "mg", "md", "me", "mw", "mr", "mt", "mi", "mj", "mk", "mm", "ml", "mq", "mn", "mo", "mp", "mu", "na", "ns",
			"nf", "ng", "nd", "ne", "nw", "nr", "nt", "ni", "nj", "nh", "nk", "nm", "nl", "nq", "nn", "ny", "nu", "nv", "nc",
			"nx", "no", "oo", "op", "pa", "ps", "pf", "pg", "pd", "pw", "pr", "pt", "pi", "pj", "pk", "pm", "pl", "pq", "po", "pu",
			"qi", "qb", "qj", "qh", "qk", "qm", "ql", "qq", "qy", "qn", "qu", "qc", "qx", "qz", "rf", "rg", "rd", "re",
			"rr", "rt", "ri", "ry", "rp", "ru", "rc", "rv", "rz", "ro", "sa", "ss", "sf", "sg", "sd", "se", "sr", "st", "ia",
			"is", "if", "ig", "id", "ie", "ir", "it", "ii", "ip", "iu", "ib", "ix", "ic", "ih", "iv", "iz",
			"io", "si", "sy", "sp", "su", "sc", "sv", "sz", "so", "ta", "ts", "tf", "tg", "td", "te", "tt", "ti", "tj", "tk",
			"tm", "tq", "ty", "tp", "tu", "tc", "tv", "tz", "to", "wa", "ws", "wf", "wg", "ww", "wr", "wt", "wo", "wu", "xi",
			"xb", "xj", "xh", "xk", "xm", "xl", "xq", "xy", "xn", "xu", "xc", "xx", "xz", "ya", "yf", "yg", "yd", "ye", "yi",
			"yl", "yq", "yo", "yy", "yp", "yu", "yc", "yx", "yz", "za", "zs", "zf", "zg", "zd", "ze", "zw", "zr", "zt", "va",
			"vs", "vf", "vg", "vd", "ve", "vr", "vt", "vi", "vy", "vp", "vu", "vb", "vx", "vc", "vh", "vv",
			"vz", "vo", "zi", "zy", "zp", "zu", "zc", "zv", "zz", "zo"};
	// 紫光双拼
	private static final String[] ziguangPY = new String[] {"oa", "op", "or", "os", "oq", "ba", "bp", "br", "bs", "bq", "bk", "bw", "bt", "bi", "bf",
			"bb", "bd", "by", "bz", "bo", "bu", "ca", "cp", "cr", "cs", "cq", "ce", "ct", "aa", "ap", "ar", "as", "aq", "ae",
			"aw", "at", "ai", "ah", "az", "au", "ay", "al", "ag", "an", "am", "ao", "ci", "ch", "cz", "cu", "cl",
			"cn", "cm", "co", "da", "dp", "dr", "ds", "dq", "de", "dt", "di", "df", "db", "dd", "dz", "dj", "dh", "dz", "du",
			"dl", "dn", "dm", "do", "oe", "ow", "oj", "fa", "fr", "fs", "fk", "fw", "ft", "fo", "fz", "fu", "ga", "gp", "gr", "gs",
			"gq", "ge", "gk", "gw", "gt", "gh", "gz", "gu", "gx", "gy", "gl", "gg", "gn", "gm", "go", "ha", "hp", "hr", "hs",
			"hq", "he", "hk", "hw", "ht", "hh", "hz", "hu", "hx", "hy", "hl", "hg", "hn", "hm", "ho", "ji", "jx", "jf",
			"jg", "jb", "jd", "jy", "jz", "jh", "jj", "ju", "jl", "jn", "jm", "ka", "kp", "kr", "ks", "kq", "ke", "kw",
			"kt", "kh", "kz", "ku", "kx", "ky", "kl", "kg", "kn", "km", "ko", "la", "lp", "lr", "ls", "lq", "le", "lk", "lt",
			"li", "lx", "lf", "lg", "lb", "ld", "ly", "lz", "lj", "lh", "lz", "lu", "lv", "ll", "ln", "lm", "lo", "ma", "mp",
			"mr", "ms", "mq", "me", "mk", "mw", "mt", "mi", "mf", "mb", "md", "my", "mz", "mj", "mo", "mz", "mu", "na", "np",
			"nr", "ns", "nq", "ne", "nk", "nw", "nt", "ni", "nf", "ng", "nb", "nd", "ny", "nz", "nj", "nh", "nu", "nv", "nl",
			"nn", "no", "oo", "oz", "pa", "pp", "pr", "ps", "pq", "pk", "pw", "pt", "pi", "pf", "pb", "pd", "py", "pz", "po", "pu",
			"qi", "qx", "qf", "qg", "qb", "qd", "qy", "qz", "qh", "qj", "qu", "ql", "qn", "qm", "rr", "rs", "rq", "re",
			"rw", "rt", "ri", "rh", "rz", "ru", "rl", "rn", "rm", "ro", "sa", "sp", "sr", "ss", "sq", "se", "sw", "st", "ia",
			"ip", "ir", "is", "iq", "ie", "iw", "it", "ii", "iz", "iu", "ix", "iy", "il", "ig", "in", "im",
			"io", "si", "sh", "sz", "su", "sl", "sn", "sm", "so", "ta", "tp", "tr", "ts", "tq", "te", "tt", "ti", "tf", "tb",
			"td", "tz", "th", "tz", "tu", "tl", "tn", "tm", "to", "wa", "wp", "wr", "ws", "wk", "ww", "wt", "wo", "wu", "xi",
			"xx", "xf", "xg", "xb", "xd", "xy", "xz", "xh", "xj", "xu", "xl", "xn", "xm", "ya", "yr", "ys", "yq", "ye", "yi",
			"yy", "yz", "yo", "yh", "yz", "yu", "yl", "yn", "ym", "za", "zp", "zr", "zs", "zq", "ze", "zk", "zw", "zt", "ua",
			"up", "ur", "us", "uq", "ue", "uw", "ut", "ui", "uh", "uz", "uu", "ux", "uy", "ul", "ug", "un",
			"um", "uo", "zi", "zh", "zz", "zu", "zl", "zn", "zm", "zo"};
	// 国标双拼
	private static final String[] guobiaoPY = new String[] {"aa", "ak", "af", "ag", "ac", "ba", "bk", "bf", "bg", "bc", "bb", "br", "bh", "bi", "bd",
			"bm", "bt", "bl", "bj", "bo", "bu", "ca", "ck", "cf", "cg", "cc", "ce", "ch", "ia", "ik", "if", "ig", "ic", "ie",
			"ir", "ih", "ii", "is", "ip", "iu", "iy", "iw", "in", "iv", "iz", "io", "ci", "cs", "cp", "cu", "cw",
			"cv", "cz", "co", "da", "dk", "df", "dg", "dc", "de", "dh", "di", "dd", "dm", "dt", "dj", "dy", "ds", "dp", "du",
			"dw", "dv", "dz", "do", "ae", "ar", "al", "fa", "ff", "fg", "fb", "fr", "fh", "fo", "fp", "fu", "ga", "gk", "gf", "gg",
			"gc", "ge", "gb", "gr", "gh", "gs", "gp", "gu", "gq", "gy", "gw", "gn", "gv", "gz", "go", "ha", "hk", "hf", "hg",
			"hc", "he", "hb", "hr", "hh", "hs", "hp", "hu", "hq", "hy", "hw", "hn", "hv", "hz", "ho", "ji", "jq", "jd",
			"jn", "jm", "jt", "jl", "jj", "js", "jy", "ju", "jw", "jx", "jz", "ka", "kk", "kf", "kg", "kc", "ke", "kr",
			"kh", "ks", "kp", "ku", "kq", "ky", "kw", "kn", "kv", "kz", "ko", "la", "lk", "lf", "lg", "lc", "le", "lb", "lh",
			"li", "lq", "ld", "ln", "lm", "lt", "ll", "lj", "ly", "ls", "lp", "lu", "lv", "lw", "lx", "lz", "lo", "ma", "mk",
			"mf", "mg", "mc", "me", "mb", "mr", "mh", "mi", "md", "mm", "mt", "ml", "mj", "my", "mo", "mp", "mu", "na", "nk",
			"nf", "ng", "nc", "ne", "nb", "nr", "nh", "ni", "nd", "nn", "nm", "nt", "nl", "nj", "ny", "ns", "nu", "nv", "nw",
			"nx", "no", "ao", "ap", "pa", "pk", "pf", "pg", "pc", "pb", "pr", "ph", "pi", "pd", "pm", "pt", "pl", "pj", "po", "pu",
			"qi", "qq", "qd", "qn", "qm", "qt", "ql", "qj", "qs", "qy", "qu", "qw", "qx", "qz", "rf", "rg", "rc", "re",
			"rr", "rh", "ri", "rs", "rp", "ru", "rw", "rv", "rz", "ro", "sa", "sk", "sf", "sg", "sc", "se", "sr", "sh", "ua",
			"uk", "uf", "ug", "uc", "ue", "ur", "uh", "ui", "up", "uu", "uq", "uy", "uw", "un", "uv", "uz",
			"uo", "si", "ss", "sp", "su", "sw", "sv", "sz", "so", "ta", "tk", "tf", "tg", "tc", "te", "th", "ti", "td", "tm",
			"tt", "tj", "ts", "tp", "tu", "tw", "tv", "tz", "to", "wa", "wk", "wf", "wg", "wb", "wr", "wh", "wo", "wu", "xi",
			"xq", "xd", "xn", "xm", "xt", "xl", "xj", "xs", "xy", "xu", "xw", "xx", "xz", "ya", "yf", "yg", "yc", "ye", "yi",
			"yl", "yj", "yo", "ys", "yp", "yu", "yw", "yx", "yz", "za", "zk", "zf", "zg", "zc", "ze", "zb", "zr", "zh", "va",
			"vk", "vf", "vg", "vc", "ve", "vr", "vh", "vi", "vs", "vp", "vu", "vq", "vy", "vw", "vn", "vv",
			"vz", "vo", "zi", "zs", "zp", "zu", "zw", "zv", "zz", "zo"};

	public static String[] mainPY;
	/** 不能实例化*/
	private Han2Pin() {}

	public static void initMainPinyi(String i) {
		switch (i){
			case "1":
			case "2":
				mainPY = weiruanPY;break;
			case "3":mainPY = ziranmaPY;break;
			case "4":mainPY = zhinengabcPY;break;
			case "5":mainPY = jiajiaPY;break;
			case "6":mainPY = ziguangPY;break;
			case "7":mainPY = xiaohePY;break;
			case "8":mainPY = guobiaoPY;break;
			default:mainPY = pystr;break;
		}
	}

	// 汉字转成ASCII码
	/** 获取单字的Ascii码 */
	private static int getChsAscii(String chs) {
		byte[] bytes;
		try {bytes = chs.getBytes("gbk");}
		catch (UnsupportedEncodingException ignored) {return 1;}
		if (bytes == null || bytes.length > 2 || bytes.length <= 0) return 1;
		return bytes.length == 1 ? bytes[0] : (256 * bytes[0] + 256 + bytes[1]);
	}

	/** 单字解析,一个字转换成拼音 */
	public static String convert(String str) {
		String result = "";
		int ascii = getChsAscii(str);
		if (ascii > 0 && ascii < 160) {
			result = String.valueOf((char) ascii);
		} else {
			for (int i = (pyvalue.length - 1); i >= 0; i--) {
				if (pyvalue[i] <= ascii) {
					result = mainPY[i];
					break;
				}
			}
		}
		return result;
	}

	/** 词组解析,把词组转换成拼音 */
	public static String getSelling(String chs) {
		StringBuilder buffer = new StringBuilder();
		for (int i = 0; i < chs.length(); i++) {
			String key = chs.substring(i, i + 1);
			String value = key.getBytes().length >= 2 ? convert(key) : key;
			buffer.append(value);
		}
		return buffer.toString();
	}
}
