// Reads a uiautomator dump.
//   dump: prints the app's nodes with run-specific values masked and list rows left out, so results don't depend on
//         which apps a device has.
//   find <regex>: prints the tap coordinates of the first node whose text, id, or description matches.
const fs = require('fs');
const [file, pkg, mode, pattern, index] = process.argv.slice(2);

let xml = '';
try {
	xml = fs.readFileSync(file, 'utf8');
} catch (e) {
	process.exit(0);
}

const nodes = [...xml.matchAll(/<node\b[^>]*>/g)].map(match => {
	const attrs = {};
	for (const attr of match[0].matchAll(/([\w-]+)="([^"]*)"/g)) attrs[attr[1]] = attr[2];
	return attrs;
}).filter(node => node.package === pkg);

// The contents drawer lists what's inside the APK being viewed, which differs between debug and release builds.
const DEVICE_SPECIFIC = /^(filter_RG_Folder|filter_Rb_AllFolder|filter_RB_(AllFolder1|Assets|Color|Drawable|Nodpi)$|tvApp|tvPkgName|tvVersion|browseappitem|itemLinearLayout|footer|viewfooter|viewer_icon|tv_app_name|tv_pkg_name|tv_myfile_size|mainClickMenu(Sub)?Title|tvListSize)/;

if (mode === 'dump') {
	for (const node of nodes) {
		const id = (node['resource-id'] || '').replace(`${pkg}:id/`, '');
		if (DEVICE_SPECIFIC.test(id) || (!id && node.class.endsWith('CheckBox'))) continue;
		const text = (node.text || '')
			.replace(/\d+(\.\d+)?\s?(KB|MB|GB|B|字节)(?![a-zA-Z])/g, '<SIZE>')
			.replace(/\d{4}-\d{2}-\d{2}/g, '<DATE>')
			.replace(/\d{2}:\d{2}(:\d{2})?/g, '<TIME>');
		if (id || text) console.log(`${node.class.split('.').pop()} ${id} ${text}`.trim());
	}
} else if (mode === 'find') {
	const regex = new RegExp(pattern);
	const id = n => (n['resource-id'] || '').replace(`${pkg}:id/`, '');
	const matches = nodes.filter(n => regex.test(n.text || '') || regex.test(id(n)) || regex.test(n['content-desc'] || ''));
	const node = matches[Number(index) || 0];
	if (node) {
		const b = bounds(node);
		console.log(Math.round((b[0] + b[2]) / 2), Math.round((b[1] + b[3]) / 2));
	}
} else if (mode === 'home') {
	const bar = nodes.find(n => n['resource-id'] === 'android:id/action_bar');
	if (bar) {
		const b = bounds(bar);
		const middle = Math.round((b[1] + b[3]) / 2);
		console.log(b[0] + Math.round((b[3] - b[1]) / 2), middle);
	}
}

function bounds(node) {
	return node.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/).slice(1).map(Number);
}
