(function () {
	"use strict";
	function element(id) { return document.getElementById(id); }
	var list = element("files");
	var input = element("input");
	var names = [];
	var busy = false;
	var canUpload = false;

	function message(text) {
		element("status").hidden = !text;
		element("status").textContent = text;
	}

	// The server maintains a working directory per session. Do not change it during a batch.
	function lock(value) {
		busy = value;
		element("upload").disabled = value;
		element("refresh").disabled = value;
		element("downloadAll").disabled = value;
		element("logout").disabled = value;
	}

	function request(method, path, body, done, progress) {
		var xhr = new XMLHttpRequest();
		xhr.open(method, path);
		xhr.setRequestHeader("X-Requested-With", "XMLHttpRequest");
		if (progress) xhr.upload.onprogress = progress;
		xhr.onload = function () {
			if (xhr.status === 401) return location.replace("/");
			if (xhr.status === 413) return done("上传请求超过 1 GiB 限制");
			if (xhr.status !== 200) return done("请求失败，请刷新后重试");
			var data;
			try { data = JSON.parse(xhr.responseText); }
			catch (invalid) { return done("响应异常，请刷新后重试"); }
			done(data.status === 0 ? "" : data.message || "文件不可用", data);
		};
		xhr.onerror = xhr.ontimeout = function () { done("连接中断，请检查分享设备"); };
		xhr.send(body);
	}

	function download(files, index) {
		lock(true);
		request("GET", "/createDownloadLink?filename=" + encodeURIComponent(files[index]), null, function (error, data) {
			if (error) {
				message(files[index] + " · " + error);
			} else {
				var link = document.createElement("a");
				link.href = "/download?path=" + encodeURIComponent(data.token);
				link.download = "";
				document.body.appendChild(link);
				link.click();
				document.body.removeChild(link);
			}
			if (++index < files.length) setTimeout(function () { download(files, index); }, 500);
			else lock(false);
		});
	}

	function row(name, folder, icon) {
		var item = document.createElement("li");
		var button = document.createElement("button");
		var image = document.createElement(icon ? "img" : "span");
		if (icon) {
			image.src = "data:image/png;base64," + icon;
			image.alt = "";
		} else image.className = folder ? "icon folder" : "icon";
		var label = document.createElement("span");
		label.className = "name";
		label.textContent = name === ".." ? "返回上级目录" : name;
		var action = document.createElement("span");
		action.className = "action";
		action.textContent = folder ? "›" : "下载";
		button.appendChild(image);
		button.appendChild(label);
		button.appendChild(action);
		button.onclick = function () {
			if (busy) return;
			message("");
			if (folder) {
				element("results").hidden = true;
				load(name);
			} else download([name], 0);
		};
		item.appendChild(button);
		return item;
	}

	function load(folder) {
		lock(true);
		message("");
		request("GET", "/getfiles?path=" + encodeURIComponent(folder), null, function (error, data) {
			lock(false);
			if (error) {
				canUpload = false;
				list.textContent = "";
				element("upload").hidden = element("downloadAll").hidden = true;
				element("title").textContent = "读取失败";
				message(error);
				return;
			}
			canUpload = data.NeedUploadBtn === 1;
			element("upload").hidden = element("hint").hidden = !canUpload;
			element("logout").hidden = !!data.public;
			element("public").hidden = !data.public;
			element("path").hidden = !!data.apps;
			element("path").textContent = "共享目录 " + (data.path || "/");
			element("title").textContent = data.apps ? "应用下载" : "文件传输";
			names = data.files;
			element("downloadAll").hidden = names.length < 2;
			element("empty").hidden = !!(names.length || data.dir.length);
			var rows = document.createDocumentFragment();
			data.dir.forEach(function (name) { rows.appendChild(row(name, true)); });
			names.forEach(function (name) { rows.appendChild(row(name, false, data.icon)); });
			list.textContent = "";
			list.appendChild(rows);
		});
	}

	function size(bytes) {
		var units = ["B", "KiB", "MiB", "GiB"];
		var i = 0;
		while (bytes >= 1024 && i < units.length - 1) { bytes /= 1024; i++; }
		return bytes.toFixed(i ? 2 : 0) + " " + units[i];
	}

	function upload(files) {
		if (busy || !canUpload || !files.length) return;
		lock(true);
		message("");
		element("meter").hidden = false;
		element("results").hidden = true;
		element("progress").value = 0;
		var index = 0, total = 0, completed = 0, results = [];
		files.forEach(function (file) { total += file.size; });

		function next() {
			var file = files[index];
			var body = new FormData();
			body.append("file_upload", file);
			element("current").textContent = (index + 1) + " / " + files.length + "　" + file.name;
			element("speed").textContent = "正在连接…";
			var start = performance.now(), sent = 0;
			// Sample on a timer so bursts of progress events cannot inflate the speed.
			var samples = [{ time: start, bytes: 0 }];
			var timer = setInterval(function () {
				var now = performance.now();
				var first = samples[0];
				var rate = (sent - first.bytes) * 1000 / Math.max(1, now - first.time);
				samples.push({ time: now, bytes: sent });
				if (samples.length > 4) samples.shift();
				var percent = total ? Math.floor((completed + sent) * 100 / total) : 0;
				element("progress").value = percent;
				element("speed").textContent = percent + "%　" + size(sent) + " / " + size(file.size)
						+ "　" + (sent === file.size ? "正在保存…" : size(rate) + "/s");
			}, 250);
			request("POST", "/upload", body, function (error) {
				clearInterval(timer);
				var rate = file.size * 1000 / Math.max(1, performance.now() - start);
				results.push(file.name + " · " + (error || "已上传，平均 " + size(rate) + "/s"));
				completed += file.size;
				if (++index < files.length) return next();
				element("meter").hidden = true;
				element("results").textContent = results.join("\n");
				element("results").hidden = false;
				load(".");
			}, function (event) {
				// Exclude multipart boundaries from the displayed file size.
				if (event.lengthComputable && event.total) sent = Math.round(event.loaded * file.size / event.total);
			});
		}
		next();
	}

	element("upload").onclick = function () { input.click(); };
	input.onchange = function () {
		upload(Array.prototype.slice.call(input.files));
		input.value = "";
	};
	document.ondragover = function (event) { event.preventDefault(); };
	document.ondrop = function (event) {
		event.preventDefault();
		if (event.dataTransfer) upload(Array.prototype.slice.call(event.dataTransfer.files));
	};
	element("refresh").onclick = function () { load("."); };
	element("downloadAll").onclick = function () { download(names, 0); };
	element("logout").onclick = function () {
		request("POST", "/logout", "", function (error) {
			if (error) message(error);
			else location.replace("/");
		});
	};
	load("/");
})();
