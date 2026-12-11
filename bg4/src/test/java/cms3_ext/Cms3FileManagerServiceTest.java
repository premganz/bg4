package cms3_ext;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.apache.commons.io.FileUtils;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class Cms3FileManagerServiceTest {
	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private File root;
	private Cms3FileManagerService service;

	@Before
	public void setUp() throws Exception {
		root = temporaryFolder.newFolder("cms1");
		new File(root, "content/one").mkdirs();
		new File(root, "content/two").mkdirs();
		FileUtils.write(new File(root, "content/one/article.txt"), "first", "UTF-8");
		service = new Cms3FileManagerService(root);
	}

	@Test
	public void movesCopiesRenamesAndDeletesFiles() throws Exception {
		service.paste("content/one/article.txt", "content/two", true);
		assertFalse(new File(root, "content/one/article.txt").exists());
		assertTrue(new File(root, "content/two/article.txt").isFile());

		service.paste("content/two/article.txt", "content/one", false);
		assertTrue(new File(root, "content/one/article.txt").isFile());
		service.paste("content/two/article.txt", "content/one", false, "article-copy.txt");
		assertTrue(new File(root, "content/one/article-copy.txt").isFile());

		service.rename("content/two/article.txt", "renamed.txt");
		assertTrue(new File(root, "content/two/renamed.txt").isFile());

		service.delete("content/two/renamed.txt");
		assertFalse(new File(root, "content/two/renamed.txt").exists());
	}

	@Test
	public void copiesToANewNameInTheSameDirectory() throws Exception {
		assertEquals("content/one/article-copy.txt",
				service.paste("content/one/article.txt", "content/one/article-copy.txt", false));
		assertEquals("first",
				FileUtils.readFileToString(new File(root, "content/one/article-copy.txt"), "UTF-8"));
		assertTrue(new File(root, "content/one/article.txt").isFile());
	}

	@Test
	public void readsAndSavesTextContent() throws Exception {
		assertEquals("first", service.read("content/one/article.txt").content);
		service.save("content/one/article.txt", "updated");
		assertEquals("updated",
				FileUtils.readFileToString(new File(root, "content/one/article.txt"), "UTF-8"));
	}

	@Test
	public void createsFilesAndFoldersForTerminalCommands() throws Exception {
		assertEquals("content/one/drafts", service.makeDirectory("content/one/drafts"));
		assertEquals("content/one/drafts/note.txt",
				service.makeFile("content/one/drafts/note.txt"));
		assertTrue(new File(root, "content/one/drafts").isDirectory());
		assertTrue(new File(root, "content/one/drafts/note.txt").isFile());
		assertEquals(0, service.size("content/one/drafts/note.txt"));
	}

	@Test
	public void readsAHeadAndCalculatesFolderSize() throws Exception {
		FileUtils.write(new File(root, "content/one/lines.txt"), "one\ntwo\nthree\n", "UTF-8");
		assertEquals("one" + System.lineSeparator() + "two",
				service.head("content/one/lines.txt", 2));
		assertEquals(new File(root, "content/one/article.txt").length()
				+ new File(root, "content/one/lines.txt").length(),
				service.size("content/one"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsPathsOutsideRoot() throws Exception {
		service.read("../outside.txt");
	}

	@Test(expected = IllegalArgumentException.class)
	public void protectsRootFromDeletion() throws Exception {
		service.delete("");
	}

	@Test
	public void createsDatedZipBackupWithoutNestingOldBackups() throws Exception {
		FileUtils.write(new File(root, "cms-backup-old.zip"), "old", "UTF-8");
		String backupPath = service.backup();
		File backup = new File(root, backupPath);

		assertTrue(backupPath.matches("cms-backup-\\d{8}-\\d{6}(?:-\\d+)?\\.zip"));
		assertTrue(backup.isFile());
		Set<String> entries = new HashSet<String>();
		try (ZipFile zip = new ZipFile(backup)) {
			Enumeration<? extends ZipEntry> zipEntries = zip.entries();
			while (zipEntries.hasMoreElements()) {
				entries.add(zipEntries.nextElement().getName());
			}
		}
		assertTrue(entries.contains("content/one/article.txt"));
		assertFalse(entries.contains("cms-backup-old.zip"));
	}
}
