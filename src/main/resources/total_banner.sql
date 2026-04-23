-- total banner dummy data
-- Requires member id 31 to exist before this file is imported.

INSERT INTO banner (
    member_id, title, main_img, link_url,
    start_at, end_at, state, sort_no,
    description, created, updated
)
VALUES
    (31, 'Main Banner 01', 'banner/banner1.jpg', '/products?banner=1', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 1, 'Active dummy banner 01.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 02', 'banner/banner2.jpg', '/products?banner=2', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 2, 'Active dummy banner 02.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 03', 'banner/banner3.jpg', '/products?banner=3', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 3, 'Active dummy banner 03.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 04', 'banner/banner4.jpg', '/products?banner=4', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 4, 'Active dummy banner 04.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 05', 'banner/banner5.jpg', '/products?banner=5', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 5, 'Active dummy banner 05.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 06', 'banner/banner6.jpg', '/products?banner=6', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 6, 'Active dummy banner 06.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 07', 'banner/banner7.jpg', '/products?banner=7', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 7, 'Active dummy banner 07.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 08', 'banner/banner8.png', '/products?banner=8', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 8, 'Active dummy banner 08.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00'),
    (31, 'Main Banner 09', 'banner/banner9.jpg', '/products?banner=9', DATE '2026-04-20', DATE '2026-06-01', 'ACTIVE', 9, 'Active dummy banner 09.', TIMESTAMP '2026-04-20 00:00:00', TIMESTAMP '2026-04-20 00:00:00');