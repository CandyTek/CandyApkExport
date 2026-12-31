// Make a per-run copy. Never point an export at the user's normal backup folder.
const fs = require('fs');
const [input, output, folder, port, upload, ranges] = process.argv.slice(2);
if (!/^\/Download\/ApkToolHua-test\.[a-zA-Z0-9]{10}\/[\w-]+$/.test(folder)
		|| !/^\d{4,5}$/.test(port) || +port < 1024 || +port > 65535) {
	throw new Error('Invalid test directory or port');
}
let xml = fs.readFileSync(input, 'utf8').replace(/<map\s*\/>/, '<map></map>');
if (!xml.includes('</map>')) throw new Error('Invalid preferences');
xml = xml.replace(/<string name="(?:User_MainFolder|webFolder|serverPort|font_apk)">[^<]*<\/string>/g, '')
	.replace(/<boolean name="(?:multiThread|allowUpload|webUploadEnabled|webCodeEnabled)"[^>]*>/g, '');
const values = [
	'<string name="webFolder">/storage/emulated/0' + folder + '/WebShare</string>',
	'<boolean name="webCodeEnabled" value="true" />',
	'<string name="User_MainFolder">' + folder + '</string>',
	'<string name="serverPort">' + port + '</string>',
	'<string name="font_apk">?P-?C</string>',
	'<boolean name="webUploadEnabled" value="' + (upload === 'true') + '" />',
	'<boolean name="multiThread" value="' + (ranges === 'true') + '" />'
];
fs.writeFileSync(output, xml.replace('</map>', values.join('\n') + '\n</map>'), {mode: 0o600});
