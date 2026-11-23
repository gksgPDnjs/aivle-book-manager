
require("dotenv").config();

const jsonServer = require("json-server");
const express = require("express");
const bcrypt = require("bcryptjs");
const crypto = require("node:crypto");
const adminAuth = require("./admin-auth.cjs");
const { GENRES, classifyGenre } = require("./genreClassifier.cjs");

const server = jsonServer.create();
const router = jsonServer.router("db.json");
const middlewares = jsonServer.defaults();

const MASTER_PASSWORD = process.env.MASTER_PASSWORD;

if (!MASTER_PASSWORD || MASTER_PASSWORD.length < 11) {
  throw new Error(
    "MASTER_PASSWORD를 .env에 11자 이상으로 설정해 주세요."
  );
}

// 서버 내부에서 사용하는 도서 조회 함수
const findBook = (id) => {
  return router.db
    .get("books")
    .find((book) => String(book.id) === String(id))
    .value();
};

// 비밀번호 비교
const verifyPassword = async (book, password) => {
  if (typeof password !== "string" || !password) {
    return false;
  }

  const masterBuffer = Buffer.from(MASTER_PASSWORD);
  const inputBuffer = Buffer.from(password);

  const isMaster =
    masterBuffer.length === inputBuffer.length &&
    crypto.timingSafeEqual(masterBuffer, inputBuffer);

  if (isMaster) {
    return true;
  }

  if (typeof book.passwordHash !== "string") {
    return false;
  }

  return bcrypt.compare(password, book.passwordHash);
};

// 비밀번호 정보 제거
const sanitizeBook = (book) => {
  if (!book || typeof book !== "object") {
    return book;
  }

  const { password, passwordHash, ...safeBook } = book;
  return safeBook;
};

// Render terminates TLS at its reverse proxy. Do not trust arbitrary proxy chains.
server.set("trust proxy", process.env.NODE_ENV === "production" ? 1 : false);

// Mount before JSON Server's permissive CORS, logger and large JSON parser.
server.use(
  "/admin",
  adminAuth({
    getBooks: () => router.db.get("books").value() || [],
  })
);

server.use(middlewares);
server.use(express.json({ limit: "20mb" }));

// 조회 응답에서 비밀번호 정보 제거
router.render = (req, res) => {
  const data = res.locals.data;

  if (Array.isArray(data)) {
    return res.jsonp(data.map(sanitizeBook));
  }

  return res.jsonp(sanitizeBook(data));
};

// 도서 등록 시 비밀번호 해시 저장
server.post("/books", async (req, res, next) => {
  try {
    // API Key는 분류 호출에만 사용하고 저장 데이터에서 반드시 제외
    const {
      password,
      passwordHash,
      id,
      genreApiKey,
      ...bookData
    } = req.body;

    if (typeof password !== "string" || password.length < 8) {
      return res.status(400).json({
        message: "도서 비밀번호는 8자 이상 입력해 주세요.",
      });
    }

    if (
      typeof bookData.title !== "string" ||
      !bookData.title.trim() ||
      typeof bookData.author !== "string" ||
      !bookData.author.trim() ||
      typeof bookData.content !== "string" ||
      !bookData.content.trim()
    ) {
      return res.status(400).json({
        message: "제목, 저자, 내용을 입력해 주세요.",
      });
    }

    const genre = await classifyGenre({
      title: bookData.title,
      author: bookData.author,
      content: bookData.content,
      genre: bookData.genre,
      apiKey: genreApiKey,
    });

    req.body = {
      ...bookData,
      genre,
      passwordHash: await bcrypt.hash(password, 12),
    };

    next();
  } catch (error) {
    if (error.status) {
      return res.status(error.status).json({
        message: error.message,
      });
    }

    next(error);
  }
});

// 도서 수정 전 비밀번호 확인
server.post("/books/:id/verify", async (req, res) => {
  try {
    const book = findBook(req.params.id);

    if (!book) {
      return res.status(404).json({
        message: "도서를 찾을 수 없습니다.",
      });
    }

    const verified = await verifyPassword(
      book,
      req.body?.password
    );

    if (!verified) {
      return res.status(403).json({
        message: "비밀번호가 올바르지 않습니다.",
      });
    }

    return res.json({ verified: true });
  } catch (error) {
    console.error("비밀번호 인증 오류:", error);

    return res.status(500).json({
      message: "비밀번호 확인 중 오류가 발생했습니다.",
    });
  }
});

// 즐겨찾기 전용 API
server.patch("/books/:id/favorite", (req, res) => {
  const book = findBook(req.params.id);

  if (!book) {
    return res.status(404).json({
      message: "도서를 찾을 수 없습니다.",
    });
  }

  const updatedBook = router.db
    .get("books")
    .find(
      (item) => String(item.id) === String(req.params.id)
    )
    .assign({
      isFavorite: !Boolean(book.isFavorite),
    })
    .write();

  return res.json(sanitizeBook(updatedBook));
});

// 도서 수정 및 삭제 권한 검사
server.use("/books/:id", async (req, res, next) => {
  if (!["PATCH", "PUT", "DELETE"].includes(req.method)) {
    return next();
  }

  try {
    const book = findBook(req.params.id);

    if (!book) {
      return res.status(404).json({
        message: "도서를 찾을 수 없습니다.",
      });
    }

    const password = req.get("X-Book-Password");

    const verified = await verifyPassword(book, password);

    if (!verified) {
      return res.status(403).json({
        message: "비밀번호가 올바르지 않습니다.",
      });
    }

    if (req.method !== "DELETE") {
      // 비밀번호 해시 및 도서 ID 직접 변경 방지
      const {
        password: ignoredPassword,
        passwordHash: ignoredHash,
        id: ignoredId,
        ...safeBody
      } = req.body;

      if (
        Object.prototype.hasOwnProperty.call(safeBody, "genre") &&
        !GENRES.includes(safeBody.genre)
      ) {
        return res.status(400).json({
          message: "허용되지 않은 도서 분야입니다.",
        });
      }

      req.body = safeBody;
    }

    next();
  } catch (error) {
    console.error("도서 권한 검사 오류:", error);

    return res.status(500).json({
      message: "도서 권한 검사 중 오류가 발생했습니다.",
    });
  }
});

// JSON Server 기본 CRUD
server.use(router);

// 오류 처리
server.use((error, req, res, next) => {
  console.error("서버 처리 오류");

  if (res.headersSent) {
    return next(error);
  }

  return res.status(500).json({
    message: "서버 처리 중 오류가 발생했습니다.",
  });
});

server.listen(process.env.PORT || 3000, () => {
  console.log("JSON Server 실행: http://localhost:3000");
});
