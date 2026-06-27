INSERT INTO dog (id, name, description)
VALUES (1, 'Prancer', 'A neurotic, man-hating, animal-hating, children-hating dog that looks like a gremlin.')
ON CONFLICT DO NOTHING;
INSERT INTO dog (id, name, description)
VALUES (2, 'Buddy', 'A very good boy who loves to play fetch and eat treats.')
ON CONFLICT DO NOTHING;
INSERT INTO dog (id, name, description)
VALUES (3, 'Luna', 'A calm and sweet golden retriever looking for a quiet home.')
ON CONFLICT DO NOTHING;