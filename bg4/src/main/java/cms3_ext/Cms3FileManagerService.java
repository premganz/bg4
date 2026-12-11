package cms3_ext;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.commons.io.FileUtils;
import org.spo.ifs3.template.web.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class Cms3FileManagerService {
	private static final long MAX_TEXT_FILE_SIZE = 2L * 1024L * 1024L;
	private final File root;

	@Autowired
	public Cms3FileManagerService(Constants constants) throws IOException {
		this(new File(constants.getRepoPath()));
	}

	Cms3FileManagerService(File root) throws IOException {
		this.root = root.getCanonicalFile();
		if (!this.root.isDirectory()) {
			throw new IOException("CMS root is not a directory: " + this.root);
		}
	}

	public Node tree() throws IOException {
		return node(root, "");
	}

	public FileContent read(String relativePath) throws IOException {
		File file = resolve(relativePath);
		if (!file.isFile()) {
			throw new IllegalArgumentException("The selected path is not a file.");
		}
		if (!isTextFile(file)) {
			return new FileContent(relativePath, "", false, file.length());
		}
		if (file.length() > MAX_TEXT_FILE_SIZE) {
			throw new IllegalArgumentException("Text previews are limited to 2 MB.");
		}
		return new FileContent(relativePath, FileUtils.readFileToString(file, "UTF-8"),
				true, file.length());
	}

	public void save(String relativePath, String content) throws IOException {
		File file = resolve(relativePath);
		if (!file.isFile() || !isTextFile(file)) {
			throw new IllegalArgumentException("Only existing text files can be saved.");
		}
		FileUtils.write(file, content == null ? "" : content, "UTF-8");
	}

	public String makeDirectory(String relativePath) throws IOException {
		File target = resolveNewTarget(relativePath);
		if (!target.getParentFile().isDirectory()) {
			throw new IllegalArgumentException("The parent folder does not exist.");
		}
		Files.createDirectory(target.toPath());
		return relative(target);
	}

	public String makeFile(String relativePath) throws IOException {
		File target = resolveNewTarget(relativePath);
		if (!target.getParentFile().isDirectory()) {
			throw new IllegalArgumentException("The parent folder does not exist.");
		}
		Files.createFile(target.toPath());
		return relative(target);
	}

	public String head(String relativePath, int lines) throws IOException {
		if (lines < 1 || lines > 1000) {
			throw new IllegalArgumentException("Line count must be between 1 and 1000.");
		}
		File file = resolve(relativePath);
		if (!file.isFile() || !isTextFile(file)) {
			throw new IllegalArgumentException("Head is available only for text files.");
		}
		if (file.length() > MAX_TEXT_FILE_SIZE) {
			throw new IllegalArgumentException("Text previews are limited to 2 MB.");
		}
		List<String> allLines = FileUtils.readLines(file, "UTF-8");
		int count = Math.min(lines, allLines.size());
		return String.join(System.lineSeparator(), allLines.subList(0, count));
	}

	public long size(String relativePath) throws IOException {
		File target = resolve(relativePath);
		if (target.isFile()) {
			return target.length();
		}
		long total = 0;
		try (java.util.stream.Stream<Path> paths = Files.walk(target.toPath())) {
			java.util.Iterator<Path> iterator = paths.iterator();
			while (iterator.hasNext()) {
				Path path = iterator.next();
				if (Files.isSymbolicLink(path)) {
					throw new IllegalArgumentException(
							"Folders containing symbolic links cannot be measured.");
				}
				if (Files.isRegularFile(path)) {
					total += Files.size(path);
				}
			}
		}
		return total;
	}

	public void rename(String relativePath, String newName) throws IOException {
		File source = resolve(relativePath);
		assertNotRoot(source);
		requireSimpleName(newName);
		File target = resolveTarget(join(parentPath(relativePath), newName));
		if (target.exists()) {
			throw new IllegalArgumentException("A file or folder with that name already exists.");
		}
		Files.move(source.toPath(), target.toPath());
	}

	public void delete(String relativePath) throws IOException {
		File file = resolve(relativePath);
		assertNotRoot(file);
		FileUtils.forceDelete(file);
	}

	public synchronized String backup() throws IOException {
		String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
		File target = resolveTarget("cms-backup-" + timestamp + ".zip");
		if (target.exists()) {
			target = resolveTarget("cms-backup-" + timestamp + "-"
					+ System.currentTimeMillis() + ".zip");
		}

		Path temporary = Files.createTempFile(root.getParentFile().toPath(),
				".cms-backup-", ".zip");
		try {
			try (ZipOutputStream zip = new ZipOutputStream(
					new FileOutputStream(temporary.toFile()))) {
				java.util.Iterator<Path> paths =
						Files.walk(root.toPath()).filter(path -> !path.equals(root.toPath()))
								.iterator();
				while (paths.hasNext()) {
					Path path = paths.next();
					if (Files.isSymbolicLink(path) || isBackupArchive(path)) {
						continue;
					}
					String name = root.toPath().relativize(path).toString()
							.replace(File.separatorChar, '/');
					ZipEntry entry = new ZipEntry(name + (Files.isDirectory(path) ? "/" : ""));
					zip.putNextEntry(entry);
					if (Files.isRegularFile(path)) {
						Files.copy(path, zip);
					}
					zip.closeEntry();
				}
			}
			Files.move(temporary, target.toPath());
			return relative(target);
		}
		finally {
			Files.deleteIfExists(temporary);
		}
	}

	public String paste(String sourcePath, String destinationPath, boolean move)
			throws IOException {
		return paste(sourcePath, destinationPath, move, null);
	}

	public String paste(String sourcePath, String destinationPath, boolean move,
			String requestedName)
			throws IOException {
		File source = resolve(sourcePath);
		assertNotRoot(source);
		File destination = resolveTarget(destinationPath);
		File destinationDirectory;
		String targetName;
		if (destination.isDirectory()) {
			destinationDirectory = destination;
			targetName = requestedName == null || requestedName.trim().isEmpty()
					? source.getName() : requestedName.trim();
		}
		else {
			if (destination.exists()) {
				throw new IllegalArgumentException("Paste destination already exists and is not a folder.");
			}
			if (requestedName != null && !requestedName.trim().isEmpty()) {
				throw new IllegalArgumentException("A name cannot be supplied with a file destination.");
			}
			destinationDirectory = destination.getParentFile();
			targetName = destination.getName();
		}
		if (destinationDirectory == null || !destinationDirectory.isDirectory()) {
			throw new IllegalArgumentException("Paste destination folder does not exist.");
		}
		requireSimpleName(targetName);
		File target = new File(destinationDirectory, targetName).getCanonicalFile();
		if (target.exists()) {
			throw new IllegalArgumentException("A file or folder with that name already exists.");
		}
		if (source.isDirectory() && isWithin(source, target)) {
			throw new IllegalArgumentException("A folder cannot be copied or moved inside itself.");
		}

		if (move) {
			Files.move(source.toPath(), target.toPath());
		}
		else if (source.isDirectory()) {
			assertNoSymbolicLinks(source);
			FileUtils.copyDirectory(source, target);
		}
		else {
			FileUtils.copyFile(source, target);
		}
		return relative(target);
	}

	private Node node(File file, String relativePath) throws IOException {
		List<Node> children = new ArrayList<Node>();
		if (file.isDirectory()) {
			File[] files = file.listFiles();
			if (files == null) {
				throw new IOException("Unable to list directory: " + file);
			}
			Arrays.sort(files, new Comparator<File>() {
				@Override
				public int compare(File left, File right) {
					if (left.isDirectory() != right.isDirectory()) {
						return left.isDirectory() ? -1 : 1;
					}
					return left.getName().compareToIgnoreCase(right.getName());
				}
			});
			for (File child : files) {
				Path childPath = child.toPath();
				if (Files.isSymbolicLink(childPath)) {
					continue;
				}
				File canonical = child.getCanonicalFile();
				if (isWithin(root, canonical)) {
					children.add(node(canonical, join(relativePath, child.getName())));
				}
			}
		}
		String name = relativePath.isEmpty() ? "cms1" : file.getName();
		return new Node(name, relativePath, file.isDirectory(), file.length(), children);
	}

	private File resolve(String relativePath) throws IOException {
		File resolved = resolveTarget(relativePath);
		if (!resolved.exists()) {
			throw new IllegalArgumentException("Path does not exist.");
		}
		return resolved;
	}

	private File resolveNewTarget(String relativePath) throws IOException {
		if (relativePath == null || relativePath.trim().isEmpty()) {
			throw new IllegalArgumentException("Enter a file or folder path.");
		}
		File target = resolveTarget(relativePath.trim());
		assertNotRoot(target);
		if (target.exists()) {
			throw new IllegalArgumentException("A file or folder with that path already exists.");
		}
		return target;
	}

	private File resolveTarget(String relativePath) throws IOException {
		String path = relativePath == null ? "" : relativePath.replace('\\', '/');
		if (path.startsWith("/")) {
			throw new IllegalArgumentException("Absolute paths are not allowed.");
		}
		File resolved = new File(root, path).getCanonicalFile();
		if (!isWithin(root, resolved)) {
			throw new IllegalArgumentException("Path is outside the CMS root.");
		}
		File requested = new File(root, path);
		if (Files.isSymbolicLink(requested.toPath())) {
			throw new IllegalArgumentException("Symbolic links are not allowed.");
		}
		return resolved;
	}

	private boolean isTextFile(File file) {
		String name = file.getName().toLowerCase(Locale.ENGLISH);
		String[] suffixes = { ".txt", ".xml", ".json", ".html", ".htm", ".css", ".js",
				".java", ".groovy", ".properties", ".yml", ".yaml", ".csv", ".md", ".bak" };
		for (String suffix : suffixes) {
			if (name.endsWith(suffix)) {
				return true;
			}
		}
		return false;
	}

	private void assertNotRoot(File file) throws IOException {
		if (root.equals(file.getCanonicalFile())) {
			throw new IllegalArgumentException("The CMS root cannot be modified.");
		}
	}

	private void requireSimpleName(String name) {
		if (name == null || name.trim().isEmpty() || ".".equals(name) || "..".equals(name)
				|| name.indexOf('/') >= 0 || name.indexOf('\\') >= 0) {
			throw new IllegalArgumentException("Enter a valid file or folder name.");
		}
	}

	private void assertNoSymbolicLinks(File directory) throws IOException {
		try (java.util.stream.Stream<Path> stream = Files.walk(directory.toPath())) {
			java.util.Iterator<Path> paths = stream.iterator();
			while (paths.hasNext()) {
				Path path = paths.next();
				if (Files.isSymbolicLink(path)) {
					throw new IllegalArgumentException(
							"Folders containing symbolic links cannot be copied.");
				}
			}
		}
	}

	private boolean isWithin(File parent, File child) throws IOException {
		return child.getCanonicalFile().toPath().startsWith(parent.getCanonicalFile().toPath());
	}

	private boolean isBackupArchive(Path path) {
		return path.getParent() != null && path.getParent().equals(root.toPath())
				&& path.getFileName().toString().startsWith("cms-backup-")
				&& path.getFileName().toString().endsWith(".zip");
	}

	private String relative(File file) throws IOException {
		return root.toPath().relativize(file.getCanonicalFile().toPath()).toString()
				.replace(File.separatorChar, '/');
	}

	private String parentPath(String path) {
		int separator = path.lastIndexOf('/');
		return separator < 0 ? "" : path.substring(0, separator);
	}

	private String join(String parent, String child) {
		return parent == null || parent.isEmpty() ? child : parent + "/" + child;
	}

	public static class Node {
		public final String name;
		public final String path;
		public final boolean directory;
		public final long size;
		public final List<Node> children;

		public Node(String name, String path, boolean directory, long size,
				List<Node> children) {
			this.name = name;
			this.path = path;
			this.directory = directory;
			this.size = size;
			this.children = children == null ? Collections.<Node>emptyList() : children;
		}
	}

	public static class FileContent {
		public final String path;
		public final String content;
		public final boolean text;
		public final long size;

		public FileContent(String path, String content, boolean text, long size) {
			this.path = path;
			this.content = content;
			this.text = text;
			this.size = size;
		}
	}
}
