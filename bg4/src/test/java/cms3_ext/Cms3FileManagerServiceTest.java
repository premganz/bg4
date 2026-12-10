package cms3_ext;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;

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

		service.rename("content/two/article.txt", "renamed.txt");
		assertTrue(new File(root, "content/two/renamed.txt").isFile());

		service.delete("content/two/renamed.txt");
		assertFalse(new File(root, "content/two/renamed.txt").exists());
	}

	@Test
	public void readsAndSavesTextContent() throws Exception {
		assertEquals("first", service.read("content/one/article.txt").content);
		service.save("content/one/article.txt", "updated");
		assertEquals("updated",
				FileUtils.readFileToString(new File(root, "content/one/article.txt"), "UTF-8"));
	}

	@Test(expected = IllegalArgumentException.class)
	public void rejectsPathsOutsideRoot() throws Exception {
		service.read("../outside.txt");
	}

	@Test(expected = IllegalArgumentException.class)
	public void protectsRootFromDeletion() throws Exception {
		service.delete("");
	}
}
